package com.community.communitycp.doctor.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.community.communitycp.doctor.entity.Department;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Collection;
import java.util.List;

@Mapper
public interface DepartmentMapper extends BaseMapper<Department> {

    /**
     * 按主键查询，包含已逻辑删除的科室（自定义 SQL 不追加 is_deleted = 0，用于历史订单展示降级）
     */
    @Select("SELECT id, name, intro, sort, status, is_deleted, create_time " +
            "FROM department WHERE id = #{id}")
    Department selectByIdIncludeDeleted(@Param("id") Long id);

    /**
     * 批量查询，包含已逻辑删除的科室（调用方需保证 ids 非空且已去重）
     */
    @Select("<script>" +
            "SELECT id, name, intro, sort, status, is_deleted, create_time " +
            "FROM department WHERE id IN " +
            "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>" +
            "</script>")
    List<Department> selectBatchIdsIncludeDeleted(@Param("ids") Collection<Long> ids);
}
