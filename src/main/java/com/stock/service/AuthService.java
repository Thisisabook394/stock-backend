package com.stock.service;

import com.stock.entity.AppUser;
import com.stock.mapper.AppUserMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class AuthService {

    private final AppUserMapper appUserMapper;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthService(AppUserMapper appUserMapper) {
        this.appUserMapper = appUserMapper;
    }

    public Map<String, Object> register(String username, String password) {
        Map<String, Object> resp = new HashMap<>();

        if (username == null || username.trim().length() < 2 || password == null || password.length() < 4) {
            resp.put("ok", false);
            resp.put("error", "用户名至少 2 位，密码至少 4 位");
            return resp;
        }

        if (appUserMapper.findByUsername(username) != null) {
            resp.put("ok", false);
            resp.put("error", "用户名已存在");
            return resp;
        }

        AppUser u = new AppUser();
        u.setUsername(username);
        u.setPassword(encoder.encode(password));
        appUserMapper.insert(u);

        resp.put("ok", true);
        return resp;
    }

    public Map<String, Object> login(String username, String password) {
        Map<String, Object> resp = new HashMap<>();

        AppUser u = appUserMapper.findByUsername(username);
        if (u == null || !encoder.matches(password, u.getPassword())) {
            resp.put("ok", false);
            resp.put("error", "用户名或密码错误");
            return resp;
        }

        String token = UUID.randomUUID().toString().replace("-", "");
        appUserMapper.updateToken(u.getId(), token);

        resp.put("ok", true);
        resp.put("username", u.getUsername());
        resp.put("token", token);
        return resp;
    }

    public Long userIdByToken(String token) {
        if (token == null || token.isEmpty()) return null;
        return appUserMapper.findIdByToken(token);
    }

    /** 退出登录：作废服务端的 token */
    public Map<String, Object> logout(Long userId) {
        appUserMapper.clearToken(userId);

        Map<String, Object> resp = new HashMap<>();
        resp.put("ok", true);
        return resp;
    }

    public Map<String, Object> changePassword(Long userId, String oldPwd, String newPwd) {
        Map<String, Object> resp = new HashMap<>();

        AppUser u = appUserMapper.findById(userId);
        if (u == null || oldPwd == null || !encoder.matches(oldPwd, u.getPassword())) {
            resp.put("ok", false);
            resp.put("error", "原密码不对");
            return resp;
        }

        if (newPwd == null || newPwd.length() < 4) {
            resp.put("ok", false);
            resp.put("error", "新密码至少 4 位");
            return resp;
        }

        appUserMapper.updatePassword(userId, encoder.encode(newPwd));
        appUserMapper.clearToken(userId);

        resp.put("ok", true);
        return resp;
    }
}