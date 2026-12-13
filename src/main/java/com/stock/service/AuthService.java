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

    public void logout(Long userId) {
        appUserMapper.clearToken(userId);
    }
}