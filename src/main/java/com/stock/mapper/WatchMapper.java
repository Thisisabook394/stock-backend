package com.stock.mapper;

import com.stock.entity.Watch;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface WatchMapper {

    @Select("SELECT id, code, name FROM watch")
    List<Watch> findAll();

    @Insert("INSERT INTO watch(code, name) VALUES(#{code}, #{name})")
    void insert(Watch w);

    @Delete("DELETE FROM watch WHERE id = #{id}")
    void deleteById(Long id);
}