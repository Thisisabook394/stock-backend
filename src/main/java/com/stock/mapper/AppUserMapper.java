package com.stock.mapper;

import com.stock.entity.AppUser;
import org.apache.ibatis.annotations.*;

@Mapper
public interface AppUserMapper {

    @Select("SELECT id, username, password FROM app_user WHERE username = #{username}")
    AppUser findByUsername(String username);

    @Select("SELECT id FROM app_user WHERE token = #{token}")
    Long findIdByToken(String token);

    @Insert("INSERT INTO app_user(username, password, created_at) VALUES(#{username}, #{password}, NOW())")
    void insert(AppUser u);

    @Update("UPDATE app_user SET token = #{token} WHERE id = #{id}")
    void updateToken(@Param("id") Long id, @Param("token") String token);

    @Update("UPDATE app_user SET token = NULL WHERE id = #{id}")
    void clearToken(Long id);
}