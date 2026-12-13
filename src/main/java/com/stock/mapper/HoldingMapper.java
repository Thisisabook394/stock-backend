package com.stock.mapper;

import com.stock.entity.Holding;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface HoldingMapper {

    @Select("SELECT id, user_id, code, name, shares, cost, realized FROM holding WHERE user_id = #{userId}")
    List<Holding> findByUser(Long userId);

    @Select("SELECT id, user_id, code, name, shares, cost, realized FROM holding " +
            "WHERE user_id = #{userId} AND code = #{code} LIMIT 1")
    Holding findByUserAndCode(@Param("userId") Long userId, @Param("code") String code);

    @Insert("INSERT INTO holding(user_id, code, name, shares, cost, realized) " +
            "VALUES(#{userId}, #{code}, #{name}, #{shares}, #{cost}, #{realized})")
    void insert(Holding h);

    @Delete("DELETE FROM holding WHERE user_id = #{userId}")
    void deleteByUser(Long userId);
}