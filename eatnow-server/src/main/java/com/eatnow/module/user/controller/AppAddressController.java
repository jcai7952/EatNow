package com.eatnow.module.user.controller;

import com.eatnow.common.LoginHelper;
import com.eatnow.common.Result;
import com.eatnow.module.user.entity.AddressBook;
import com.eatnow.module.user.service.AddressBookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "顾客端-地址簿")
@RestController
@RequestMapping("/api/app/address")
@RequiredArgsConstructor
public class AppAddressController {

    private final AddressBookService addressBookService;

    @Operation(summary = "地址列表")
    @GetMapping("/list")
    public Result<List<AddressBook>> list() {
        return Result.ok(addressBookService.listByUser(LoginHelper.userId()));
    }

    @Operation(summary = "新增地址")
    @PostMapping
    public Result<AddressBook> create(@Valid @RequestBody AddressBook address) {
        return Result.ok(addressBookService.create(LoginHelper.userId(), address));
    }

    @Operation(summary = "编辑地址")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody AddressBook address) {
        addressBookService.update(LoginHelper.userId(), id, address);
        return Result.ok();
    }

    @Operation(summary = "删除地址")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        addressBookService.delete(LoginHelper.userId(), id);
        return Result.ok();
    }

    @Operation(summary = "设为默认")
    @PutMapping("/{id}/default")
    public Result<Void> setDefault(@PathVariable Long id) {
        addressBookService.setDefault(LoginHelper.userId(), id);
        return Result.ok();
    }
}
