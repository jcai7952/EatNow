package com.eatnow.module.menu.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/** 口味/规格项：{"name":"辣度","value":["微辣","中辣"]} */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FlavorItem implements Serializable {
    private String name;
    private List<String> value;
}
