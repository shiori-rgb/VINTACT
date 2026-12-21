package com.vintact.vintact.mapper;

import com.vintact.vintact.domain.WineTalk;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface WineTalkMapper {
    @Select("SELECT id,wine_id AS wineId,talk_text AS talkText,sort_order AS sortOrder FROM wine_talks WHERE wine_id=#{wineId} ORDER BY sort_order,id")
    List<WineTalk> findByWineId(@Param("wineId") Long wineId);

    @Delete("DELETE FROM wine_talks WHERE wine_id=#{wineId}")
    int deleteByWineId(@Param("wineId") Long wineId);

    @Insert("INSERT INTO wine_talks(wine_id,talk_text,sort_order) VALUES(#{wineId},#{talkText},#{sortOrder})")
    @Options(useGeneratedKeys=true,keyProperty="id")
    int insert(WineTalk talk);
}
