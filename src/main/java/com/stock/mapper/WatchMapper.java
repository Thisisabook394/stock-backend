package com.stock.mapper;

import com.stock.entity.Watch;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface WatchMapper {

    @Select("SELECT id, user_id, code, name FROM watch WHERE user_id = #{userId}")
    List<Watch> findByUser(Long userId);

    @Insert("INSERT INTO watch(user_id, code, name) VALUES(#{userId}, #{code}, #{name})")
    void insert(Watch w);

    @Delete("DELETE FROM watch WHERE id = #{id} AND user_id = #{userId}")
    void deleteByIdAndUser(@Param("id") Long id, @Param("userId") Long userId);
}