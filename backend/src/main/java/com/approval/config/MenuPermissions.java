package com.approval.config;

import cn.dev33.satoken.stp.StpInterface;
import com.approval.entity.SysRole;
import com.approval.mapper.SysMenuMapper;
import com.approval.mapper.SysRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class MenuPermissions implements StpInterface {
    private final SysMenuMapper menus;
    private final SysRoleMapper roles;

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        return menus.selectPermissionsByUserId(Long.valueOf(loginId.toString()));
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        return roles.selectRolesByUserId(Long.valueOf(loginId.toString())).stream()
                .map(SysRole::getRoleCode).toList();
    }
}
