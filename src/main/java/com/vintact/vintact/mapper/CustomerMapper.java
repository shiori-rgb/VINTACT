package com.vintact.vintact.mapper;

import com.vintact.vintact.domain.Customer;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface CustomerMapper {
    @Select("SELECT id,management_name AS managementName,management_code AS managementCode,knowledge_level AS knowledgeLevel,interest_level AS interestLevel,registered_guest_count AS registeredGuestCount,usual_price_min AS usualPriceMin,usual_price_max AS usualPriceMax,explicit_preferences AS explicitPreferences,memo,is_deleted AS deleted FROM customers WHERE is_deleted=FALSE ORDER BY management_name")
    List<Customer> findAll();

    @Select("SELECT id,management_name AS managementName,management_code AS managementCode,knowledge_level AS knowledgeLevel,interest_level AS interestLevel,registered_guest_count AS registeredGuestCount,usual_price_min AS usualPriceMin,usual_price_max AS usualPriceMax,explicit_preferences AS explicitPreferences,memo,is_deleted AS deleted FROM customers WHERE id=#{id} AND is_deleted=FALSE")
    Customer find(@Param("id") Long id);

    @Insert("INSERT INTO customers(management_name,management_code,knowledge_level,interest_level,registered_guest_count,usual_price_min,usual_price_max,explicit_preferences,memo) VALUES(#{managementName},#{managementCode},#{knowledgeLevel},#{interestLevel},#{registeredGuestCount},#{usualPriceMin},#{usualPriceMax},#{explicitPreferences},#{memo})")
    @Options(useGeneratedKeys=true, keyProperty="id")
    int insert(Customer customer);

    @Update("UPDATE customers SET management_name=#{managementName},management_code=#{managementCode},knowledge_level=#{knowledgeLevel},interest_level=#{interestLevel},registered_guest_count=#{registeredGuestCount},usual_price_min=#{usualPriceMin},usual_price_max=#{usualPriceMax},explicit_preferences=#{explicitPreferences},memo=#{memo},updated_at=CURRENT_TIMESTAMP WHERE id=#{id}")
    int update(Customer customer);

}
