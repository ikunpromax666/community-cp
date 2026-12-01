package com.community.communitycp.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.community.communitycp.admin.dto.AddDeptDTO;
import com.community.communitycp.admin.dto.AdminDeptQueryDTO;
import com.community.communitycp.admin.dto.UpdateDeptDTO;
import com.community.communitycp.admin.service.AdminDeptService;
import com.community.communitycp.admin.vo.AdminDeptVO;
import com.community.communitycp.common.constant.RedisKeyConstant;
import com.community.communitycp.common.core.BizException;
import com.community.communitycp.common.core.PageResult;
import com.community.communitycp.common.core.ResultCode;
import com.community.communitycp.common.redis.RedisService;
import com.community.communitycp.doctor.entity.Department;
import com.community.communitycp.doctor.entity.Doctor;
import com.community.communitycp.doctor.mapper.DepartmentMapper;
import com.community.communitycp.doctor.mapper.DoctorMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminDeptServiceImpl implements AdminDeptService {

    private final DepartmentMapper departmentMapper;

    private final DoctorMapper doctorMapper;

    private final RedisService redisService;

    @Override
    public PageResult<AdminDeptVO> getDeptList(AdminDeptQueryDTO queryDTO) {
        // 管理端不过滤状态（默认看全部），status 传了才筛选
        // sort 可能重复，追加 id 作为排序兜底，避免分页翻页时顺序不稳定
        IPage<Department> page = departmentMapper.selectPage(
                new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize()),
                new LambdaQueryWrapper<Department>()
                        .eq(queryDTO.getStatus() != null, Department::getStatus, queryDTO.getStatus())
                        .orderByAsc(Department::getSort)
                        .orderByAsc(Department::getId)
        );

        List<Department> records = page.getRecords();
        List<AdminDeptVO> vos = new ArrayList<>(records.size());
        for (Department d : records) {
            AdminDeptVO vo = new AdminDeptVO();
            vo.setId(String.valueOf(d.getId()));
            vo.setName(d.getName());
            vo.setIntro(d.getIntro());
            vo.setSort(d.getSort());
            vo.setStatus(d.getStatus());
            vo.setCreateTime(d.getCreateTime());
            vos.add(vo);
        }

        PageResult<AdminDeptVO> result = new PageResult<>();
        result.setRecords(vos);
        result.setTotal(page.getTotal());
        result.setPages(page.getPages());
        result.setCurrent(page.getCurrent());
        result.setSize(page.getSize());
        return result;
    }

    @Override
    public void addDept(AddDeptDTO deptDTO) {
        // 名称唯一校验：department.name 没有数据库唯一索引（表有逻辑删除，加唯一索引会与软删除冲突）
        Long exists = departmentMapper.selectCount(
                new LambdaQueryWrapper<Department>().eq(Department::getName, deptDTO.getName()));
        if (exists > 0) {
            throw new BizException(ResultCode.DEPT_NAME_EXISTS);
        }

        Department department = new Department();
        department.setName(deptDTO.getName());
        department.setIntro(deptDTO.getIntro());
        department.setSort(deptDTO.getSort());
        department.setStatus(1);
        departmentMapper.insert(department);

        // 先写库再删缓存：避免"删缓存 -> 写库"之间被读请求把旧数据回填
        redisService.delete(RedisKeyConstant.deptListKey());
    }

    @Override
    public void updateDept(UpdateDeptDTO deptDTO) {
        Long deptId = deptDTO.getId();

        // 1. 存在性校验：区分"ID 不存在"和"没改任何字段"
        Department exist = departmentMapper.selectById(deptId);
        if (exist == null) {
            throw new BizException(ResultCode.DEPT_NOT_FOUND);
        }

        //  改名后不能与"其他"科室重名（排除自身，避免前端整份提交时误报）
        if (deptDTO.getName() != null) {
            Long dup = departmentMapper.selectCount(new LambdaQueryWrapper<Department>()
                    .eq(Department::getName, deptDTO.getName())
                    .ne(Department::getId, deptId));
            if (dup > 0) {
                throw new BizException(ResultCode.DEPT_NAME_EXISTS);
            }
        }

        // 3. 只赋值非 null 字段，实现"不传 = 不修改"
        Department department = new Department();
        department.setId(deptId);
        department.setName(deptDTO.getName());
        department.setIntro(deptDTO.getIntro());
        department.setSort(deptDTO.getSort());
        department.setStatus(deptDTO.getStatus());
        departmentMapper.updateById(department);

        // 4. 先写库再删缓存；科室名冗余在医生详情里，改名/停用后必须一并失效
        redisService.delete(RedisKeyConstant.deptListKey());
        List<Doctor> doctors = doctorMapper.selectList(
                new LambdaQueryWrapper<Doctor>().eq(Doctor::getDeptId, deptId));
        for (Doctor d : doctors) {
            redisService.delete(RedisKeyConstant.doctorDetailKey(d.getUserId()));
        }
        redisService.deleteByPrefix(RedisKeyConstant.doctorDeptPrefix(deptId));
    }

    @Override
    public void deleteDept(Long id) {
        //先检查该id对应的科室是否存在
        Department exist = departmentMapper.selectById(id);
        if (exist == null) {
            throw new BizException(ResultCode.DEPT_NOT_FOUND);
        }

        //检查该科室下是否有医生关联，若关联医生，则不能删除
        Long doctorCount = doctorMapper.selectCount(new LambdaQueryWrapper<Doctor>()
                .eq(Doctor::getDeptId, id));
        if (doctorCount > 0) {
            throw new BizException(ResultCode.DEPT_HAS_DOCTOR);
        }

        //逻辑删除该科室（交给 @TableLogic 处理，删除值由全局配置决定）
        int rows = departmentMapper.deleteById(id);
        if (rows == 0) {
            throw new BizException(ResultCode.DEPT_NOT_FOUND);
        }
        // 先写库再删缓存：避免"删缓存 -> 写库"之间被读请求把旧数据回填
        redisService.delete(RedisKeyConstant.deptListKey());
        redisService.deleteByPrefix(RedisKeyConstant.doctorDeptPrefix(id));
    }
}

