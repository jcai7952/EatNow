package com.eatnow.module.table.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.eatnow.common.BusinessException;
import com.eatnow.common.LoginHelper;
import com.eatnow.common.ShopContext;
import com.eatnow.common.enums.OrderStatus;
import com.eatnow.common.enums.OrderType;
import com.eatnow.common.enums.TableStatus;
import com.eatnow.module.order.entity.Orders;
import com.eatnow.module.order.mapper.OrdersMapper;
import com.eatnow.module.table.entity.DiningTable;
import com.eatnow.module.table.mapper.DiningTableMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/** 桌台（所有查询/写入按 ShopContext 当前门店） */
@Service
@RequiredArgsConstructor
public class DiningTableService extends ServiceImpl<DiningTableMapper, DiningTable> {

    /** 进行中的订单状态：待接单/制作中/已出餐 */
    public static final List<Integer> ACTIVE_STATUSES = List.of(
            OrderStatus.TO_BE_ACCEPTED.getCode(), OrderStatus.ACCEPTED.getCode(), OrderStatus.READY.getCode());

    private final OrdersMapper ordersMapper;

    /** 当前门店桌台列表（含进行中订单数） */
    public List<DiningTable> listAll() {
        Long shopId = ShopContext.get();
        List<DiningTable> tables = lambdaQuery().eq(DiningTable::getShopId, shopId)
                .orderByAsc(DiningTable::getSort).orderByAsc(DiningTable::getTableNo).list();
        if (tables.isEmpty()) {
            return tables;
        }
        // 统计每桌进行中订单数
        List<Orders> active = ordersMapper.selectList(new LambdaQueryWrapper<Orders>()
                .select(Orders::getTableId)
                .eq(Orders::getShopId, shopId)
                .eq(Orders::getOrderType, OrderType.DINE_IN.getCode())
                .in(Orders::getStatus, ACTIVE_STATUSES)
                .isNotNull(Orders::getTableId));
        Map<Long, Long> counts = active.stream().collect(Collectors.groupingBy(Orders::getTableId, Collectors.counting()));
        tables.forEach(t -> t.setActiveOrders(counts.getOrDefault(t.getId(), 0L)));
        return tables;
    }

    public DiningTable requireById(Long id) {
        DiningTable table = id == null ? null : getById(id);
        if (table == null) {
            throw new BusinessException("桌台不存在");
        }
        return table;
    }

    /** 取桌台并校验属于当前门店（管理端写操作；SUPER 不受限） */
    public DiningTable requireInShop(Long id) {
        DiningTable table = requireById(id);
        if (!LoginHelper.isSuper() && !Objects.equals(table.getShopId(), ShopContext.get())) {
            throw new BusinessException("桌台不存在");
        }
        return table;
    }

    /** 当前门店按桌号查询（先精确，再忽略大小写） */
    public DiningTable getByNoInShop(String tableNo) {
        if (tableNo == null || tableNo.isBlank()) return null;
        String no = tableNo.trim();
        DiningTable t = lambdaQuery().eq(DiningTable::getShopId, ShopContext.get()).eq(DiningTable::getTableNo, no).one();
        if (t == null && !no.equals(no.toUpperCase())) {
            t = lambdaQuery().eq(DiningTable::getShopId, ShopContext.get()).eq(DiningTable::getTableNo, no.toUpperCase()).one();
        }
        return t;
    }

    public DiningTable create(DiningTable dto) {
        Long shopId = ShopContext.get();
        checkTableNo(shopId, dto.getTableNo(), null);
        DiningTable table = new DiningTable();
        table.setShopId(shopId);
        table.setTableNo(dto.getTableNo().trim());
        table.setArea(dto.getArea());
        table.setSeats(dto.getSeats() == null ? 4 : dto.getSeats());
        table.setStatus(TableStatus.FREE);
        table.setSort(dto.getSort() == null ? 0 : dto.getSort());
        table.setRemark(dto.getRemark());
        save(table);
        return table;
    }

    public void update(Long id, DiningTable dto) {
        DiningTable table = requireInShop(id);
        checkTableNo(table.getShopId(), dto.getTableNo(), id);
        table.setTableNo(dto.getTableNo().trim());
        table.setArea(dto.getArea());
        if (dto.getSeats() != null) table.setSeats(dto.getSeats());
        if (dto.getSort() != null) table.setSort(dto.getSort());
        table.setRemark(dto.getRemark());
        updateById(table);
    }

    public void updateStatus(Long id, Integer status) {
        if (status == null || status < 0 || status > 2) {
            throw new BusinessException("桌台状态参数错误");
        }
        DiningTable table = requireInShop(id);
        table.setStatus(status);
        updateById(table);
    }

    /** 清台：存在进行中订单时拒绝 */
    public void clear(Long id) {
        DiningTable table = requireInShop(id);
        long active = countActiveOrders(id);
        if (active > 0) {
            throw new BusinessException("该桌台还有 " + active + " 笔进行中订单，无法清台");
        }
        table.setStatus(TableStatus.FREE);
        updateById(table);
    }

    public void delete(Long id) {
        requireInShop(id);
        Long count = ordersMapper.selectCount(new LambdaQueryWrapper<Orders>().eq(Orders::getTableId, id));
        if (count != null && count > 0) {
            throw new BusinessException("该桌台已有订单记录，无法删除");
        }
        removeById(id);
    }

    public long countActiveOrders(Long tableId) {
        Long count = ordersMapper.selectCount(new LambdaQueryWrapper<Orders>()
                .eq(Orders::getTableId, tableId)
                .eq(Orders::getOrderType, OrderType.DINE_IN.getCode())
                .in(Orders::getStatus, ACTIVE_STATUSES));
        return count == null ? 0 : count;
    }

    /** 堂食订单支付成功 → 使用中 */
    public void markOccupied(Long tableId) {
        lambdaUpdate().eq(DiningTable::getId, tableId).set(DiningTable::getStatus, TableStatus.OCCUPIED).update();
    }

    /** 堂食订单结束后：若无进行中订单且当前为使用中 → 待清理 */
    public void markToCleanIfIdle(Long tableId) {
        if (tableId == null) {
            return;
        }
        if (countActiveOrders(tableId) == 0) {
            lambdaUpdate().eq(DiningTable::getId, tableId)
                    .eq(DiningTable::getStatus, TableStatus.OCCUPIED)
                    .set(DiningTable::getStatus, TableStatus.TO_CLEAN)
                    .update();
        }
    }

    private void checkTableNo(Long shopId, String tableNo, Long excludeId) {
        if (tableNo == null || tableNo.isBlank()) {
            throw new BusinessException("桌号不能为空");
        }
        DiningTable exists = lambdaQuery().eq(DiningTable::getShopId, shopId).eq(DiningTable::getTableNo, tableNo.trim()).one();
        if (exists != null && !exists.getId().equals(excludeId)) {
            throw new BusinessException("桌号已存在");
        }
    }
}
