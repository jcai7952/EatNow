package com.eatnow.module.user.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.eatnow.common.BusinessException;
import com.eatnow.module.user.entity.AddressBook;
import com.eatnow.module.user.mapper.AddressBookMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AddressBookService extends ServiceImpl<AddressBookMapper, AddressBook> {

    public List<AddressBook> listByUser(Long userId) {
        return lambdaQuery().eq(AddressBook::getUserId, userId)
                .orderByDesc(AddressBook::getIsDefault)
                .orderByDesc(AddressBook::getUpdateTime)
                .list();
    }

    /** 校验地址归属当前用户 */
    public AddressBook requireOwned(Long id, Long userId) {
        AddressBook address = getById(id);
        if (address == null || !address.getUserId().equals(userId)) {
            throw new BusinessException("地址不存在");
        }
        return address;
    }

    @Transactional
    public AddressBook create(Long userId, AddressBook address) {
        address.setId(null);
        address.setUserId(userId);
        boolean first = lambdaQuery().eq(AddressBook::getUserId, userId).count() == 0;
        if (first || Integer.valueOf(1).equals(address.getIsDefault())) {
            clearDefault(userId);
            address.setIsDefault(1);
        } else {
            address.setIsDefault(0);
        }
        save(address);
        return address;
    }

    @Transactional
    public void update(Long userId, Long id, AddressBook address) {
        AddressBook exists = requireOwned(id, userId);
        exists.setConsignee(address.getConsignee());
        exists.setPhone(address.getPhone());
        exists.setProvince(address.getProvince());
        exists.setCity(address.getCity());
        exists.setDistrict(address.getDistrict());
        exists.setDetail(address.getDetail());
        exists.setLabel(address.getLabel());
        exists.setLongitude(address.getLongitude());
        exists.setLatitude(address.getLatitude());
        if (Integer.valueOf(1).equals(address.getIsDefault())) {
            clearDefault(userId);
            exists.setIsDefault(1);
        }
        updateById(exists);
    }

    @Transactional
    public void setDefault(Long userId, Long id) {
        AddressBook address = requireOwned(id, userId);
        clearDefault(userId);
        address.setIsDefault(1);
        updateById(address);
    }

    public void delete(Long userId, Long id) {
        requireOwned(id, userId);
        removeById(id);
    }

    private void clearDefault(Long userId) {
        lambdaUpdate().eq(AddressBook::getUserId, userId).eq(AddressBook::getIsDefault, 1)
                .set(AddressBook::getIsDefault, 0).update();
    }
}
