package com.stock.mapper;

import com.stock.entity.Holding;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Delete;

import java.util.List;

@Mapper
public interface HoldingMapper {

    @Select("SELECT id, code, name, shares, cost FROM holding")
    List<Holding> findAll();
    @Insert("INSERT INTO holding(code, name, shares, cost) VALUES(#{code}, #{name}, #{shares}, #{cost})")
    void insert(Holding h);
    @Delete("DELETE FROM holding WHERE id = #{id}")
    void deleteById(Long id);
}