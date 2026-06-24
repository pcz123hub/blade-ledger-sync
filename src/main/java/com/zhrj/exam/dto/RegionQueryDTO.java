package com.zhrj.exam.dto;

import lombok.Data;

@Data
public class RegionQueryDTO {
    private String code;
    private String name;
    private Integer level;
    private Integer current = 1;
    private Integer size = 10;
}
