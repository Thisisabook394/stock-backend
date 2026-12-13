package com.stock.mapper;

import com.stock.entity.NavSnapshot;
import org.apache.ibatis.annotations.*;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface NavMapper {

    @Insert("INSERT INTO nav_snapshot(user_id, snap_date, market_value, cost_value) " +
            "VALUES(#{userId}, #{snapDate}, #{mv}, #{cv}) " +
            "ON DUPLICATE KEY UPDATE market_value = #{mv}, cost_value = #{cv}")
    void upsert(@Param("userId") Long userId, @Param("snapDate") LocalDate snapDate,
                @Param("mv") Double mv, @Param("cv") Double cv);

    @Select("SELECT id, user_id, snap_date, market_value, cost_value " +
            "FROM nav_snapshot WHERE user_id = #{userId} ORDER BY snap_date ASC")
    List<NavSnapshot> findByUser(Long userId);
}