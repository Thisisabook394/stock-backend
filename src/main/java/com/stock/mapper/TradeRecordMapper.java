package com.stock.mapper;

import com.stock.entity.TradeRecord;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface TradeRecordMapper {

    @Insert("INSERT INTO trade_record(user_id, code, name, type, trade_date, price, shares, fee, note) " +
            "VALUES(#{userId}, #{code}, #{name}, #{type}, #{tradeDate}, #{price}, #{shares}, #{fee}, #{note})")
    void insert(TradeRecord r);

    @Update("UPDATE trade_record SET code = #{code}, name = #{name}, type = #{type}, " +
            "trade_date = #{tradeDate}, price = #{price}, shares = #{shares}, fee = #{fee}, note = #{note} " +
            "WHERE id = #{id} AND user_id = #{userId}")
    void update(TradeRecord r);

    @Select("SELECT id, user_id, code, name, type, trade_date, price, shares, fee, note " +
            "FROM trade_record WHERE user_id = #{userId} ORDER BY trade_date DESC, id DESC")
    List<TradeRecord> findByUser(Long userId);

    @Select("SELECT id, user_id, code, name, type, trade_date, price, shares, fee, note " +
            "FROM trade_record WHERE user_id = #{userId} ORDER BY trade_date ASC, id ASC")
    List<TradeRecord> findAscByUser(Long userId);

    @Delete("DELETE FROM trade_record WHERE id = #{id} AND user_id = #{userId}")
    void deleteByIdAndUser(@Param("id") Long id, @Param("userId") Long userId);
}