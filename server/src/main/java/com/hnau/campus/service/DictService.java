package com.hnau.campus.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hnau.campus.entity.SysDictData;
import com.hnau.campus.entity.SysDictType;
import com.hnau.campus.mapper.SysDictDataMapper;
import com.hnau.campus.mapper.SysDictTypeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 字典业务：进程内缓存字典数据，后台修改后调用 {@link #evict(String)} 即时生效
 * <p>仅缓存启用的字典项，按 sort 升序返回。</p>
 */
@Service
@RequiredArgsConstructor
public class DictService {

    private final SysDictTypeMapper dictTypeMapper;

    private final SysDictDataMapper dictDataMapper;

    /** dictType -> 启用字典项（已排序） */
    private final Map<String, List<SysDictData>> cache = new ConcurrentHashMap<>();

    /** 字典类型列表 */
    public List<SysDictType> listTypes() {
        return dictTypeMapper.selectList(new LambdaQueryWrapper<SysDictType>()
                .orderByAsc(SysDictType::getId));
    }

    /** 指定类型的字典项（含标签颜色，供前端下拉与标签渲染） */
    public List<SysDictData> listData(String dictType) {
        return cache.computeIfAbsent(dictType, key -> dictDataMapper.selectList(
                        new LambdaQueryWrapper<SysDictData>()
                                .eq(SysDictData::getDictType, key)
                                .eq(SysDictData::getStatus, 1)
                                .orderByAsc(SysDictData::getSort)
                                .orderByAsc(SysDictData::getId))
                .stream()
                .sorted(Comparator.comparing(SysDictData::getSort, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList());
    }

    /** 键值到标签的映射，便于业务装配中文文案 */
    public Map<String, String> labelMap(String dictType) {
        Map<String, String> result = new LinkedHashMap<>();
        for (SysDictData data : listData(dictType)) {
            result.putIfAbsent(data.getDictValue(), data.getDictLabel());
        }
        return result;
    }

    /** 取字典标签，缺失时回退为原值 */
    public String label(String dictType, String value) {
        if (value == null) {
            return null;
        }
        return labelMap(dictType).getOrDefault(value, value);
    }

    /** 清除指定类型的缓存 */
    public void evict(String dictType) {
        if (dictType == null || dictType.isBlank()) {
            cache.clear();
            return;
        }
        cache.remove(dictType);
    }
}