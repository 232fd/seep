package com.master.chat.common.utils;

import cn.hutool.core.bean.BeanUtil;
import com.master.chat.common.api.SelectDTO;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Java Bean 转换工具类
 * 基于 Hutool BeanUtil 实现，替代已停止维护的 Dozer
 *
 * @author: Yang
 * @date: 2020/12/24
 * @version: 1.0.0
 * https://chatmaster.top
 * Copyright Ⓒ 2023 熊扬软件开发工作室 Limited All rights reserved.
 */
public class BeanConvertUtil {

    /**
     * List 实体类 转换器
     *
     * @param source 原数据
     * @param clz    转换类型
     * @param <T>
     * @return
     */
    public static <T, S> List<T> convertor(List<S> source, Class<T> clz) {
        if (source == null) {
            return null;
        }
        List<T> list = new ArrayList<>(source.size());
        for (S s : source) {
            list.add(convertOne(s, clz));
        }
        return list;
    }

    /**
     * List 实体类 深度转换器
     *
     * @param source 原数据
     * @param clz    转换类型
     * @param mapId  自定义转换（保留签名以兼容旧调用，Hutool 实现下忽略）
     * @return
     */
    public static <T, S> List<T> convertor(List<S> source, Class<T> clz, String mapId) {
        return convertor(source, clz);
    }

    /**
     * Set 实体类 转换器
     *
     * @param source 原数据
     * @param clz    目标对象
     * @return
     */
    public static <T, S> Set<T> convertor(Set<S> source, Class<T> clz) {
        if (source == null) {
            return null;
        }
        Set<T> set = new TreeSet<>();
        for (S s : source) {
            set.add(convertOne(s, clz));
        }
        return set;
    }

    /**
     * Set 实体类 深度转换器
     *
     * @param source 原数据
     * @param clz    目标对象
     * @param mapId  自定义转换（保留签名以兼容旧调用，Hutool 实现下忽略）
     * @return
     */
    public static <T, S> Set<T> convertor(Set<S> source, Class<T> clz, String mapId) {
        return convertor(source, clz);
    }

    /**
     * 实体类 转换器
     *
     * @param source 原数据
     * @param clz    目标对象
     * @return
     */
    public static <T, S> T convertor(S source, Class<T> clz) {
        if (source == null) {
            return null;
        }
        return convertOne(source, clz);
    }

    /**
     * 实体类 深度转换器
     *
     * @param source 原数据
     * @param clz    目标对象
     * @param mapId  自定义转换（保留签名以兼容旧调用，Hutool 实现下忽略）
     * @return
     */
    public static <T, S> T convertor(S source, Class<T> clz, String mapId) {
        return convertor(source, clz);
    }

    /**
     * 实体类复制
     *
     * @param source 原数据
     * @param object 目标对象
     */
    public static void convertor(Object source, Object object) {
        if (source == null || object == null) {
            return;
        }
        BeanUtil.copyProperties(source, object);
    }

    /**
     * 实体类深度复制
     *
     * @param source 原数据
     * @param object 目标对象
     * @param mapId  自定义转换（保留签名以兼容旧调用，Hutool 实现下忽略）
     */
    public static void convertor(Object source, Object object, String mapId) {
        convertor(source, object);
    }

    /**
     * 实体类复制
     *
     * @param source 原数据
     * @param object 目标对象
     */
    public static <T> void copyConvertor(T source, Object object) {
        convertor(source, object);
    }

    /**
     * 实体类深度复制
     *
     * @param source 原数据
     * @param object 目标对象
     * @param mapId  自定义转换（保留签名以兼容旧调用，Hutool 实现下忽略）
     */
    public static <T> void copyConvertor(T source, Object object, String mapId) {
        convertor(source, object);
    }

    /**
     * 单个对象转换
     */
    private static <T, S> T convertOne(S source, Class<T> clz) {
        if (source == null) {
            return null;
        }
        if (clz == SelectDTO.class && !(source instanceof SelectDTO)) {
            return clz.cast(toSelectDTO(source));
        }
        return BeanUtil.copyProperties(source, clz);
    }

    /**
     * 下拉选择项转换，等价于原 DozerConfig 中的字段映射：
     * PostVO/RoleVO/SysUserVO/AssistantTypeVO: name->label, id->value
     * DictTypeVO: name->label, type->value
     * ResourceVO: name->label, children 递归转换
     * 由于 chat-common 无法依赖上层业务模块的 VO，这里通过属性名反射读取
     */
    private static SelectDTO toSelectDTO(Object source) {
        SelectDTO dto = new SelectDTO();
        BeanUtil.copyProperties(source, dto, "children");
        Object name = BeanUtil.getFieldValue(source, "name");
        String className = source.getClass().getSimpleName();
        switch (className) {
            case "PostVO":
            case "RoleVO":
            case "SysUserVO":
            case "AssistantTypeVO":
                dto.setLabel(name == null ? null : name.toString());
                dto.setValue(BeanUtil.getFieldValue(source, "id"));
                break;
            case "DictTypeVO":
                dto.setLabel(name == null ? null : name.toString());
                dto.setValue(BeanUtil.getFieldValue(source, "type"));
                break;
            case "ResourceVO":
                dto.setLabel(name == null ? null : name.toString());
                Object children = BeanUtil.getFieldValue(source, "children");
                if (children instanceof Collection) {
                    List<SelectDTO> childList = new ArrayList<>();
                    for (Object child : (Collection<?>) children) {
                        childList.add(toSelectDTO(child));
                    }
                    dto.setChildren(childList);
                }
                break;
            default:
                break;
        }
        return dto;
    }

}
