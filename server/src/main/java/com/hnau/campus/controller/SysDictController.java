package com.hnau.campus.controller;

import com.hnau.campus.common.R;
import com.hnau.campus.entity.SysDictData;
import com.hnau.campus.entity.SysDictType;
import com.hnau.campus.service.DictService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 字典查询接口：前端标签与下拉统一走字典表，避免前后端各写一份枚举
 */
@RestController
@RequestMapping("/system/dict")
@RequiredArgsConstructor
public class SysDictController {

    private final DictService dictService;

    /** 字典类型列表 */
    @GetMapping("/types")
    public R<List<SysDictType>> types() {
        return R.ok(dictService.listTypes());
    }

    /** 指定类型的字典项 */
    @GetMapping("/data/{dictType}")
    public R<List<SysDictData>> data(@PathVariable String dictType) {
        return R.ok(dictService.listData(dictType));
    }
}