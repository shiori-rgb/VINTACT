package com.vintact.vintact.domain;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class Wine {
 private Long id; @NotBlank private String name; private String originalName; @NotBlank private String producer; @NotBlank private String wineType; @NotBlank private String country; private String region; private String appellation; private String characteristics; private String sweetnessCategory; @PositiveOrZero private BigDecimal referencePrice; private boolean deleted;
 public Long getId(){return id;} public void setId(Long v){id=v;} public String getName(){return name;} public void setName(String v){name=v;} public String getOriginalName(){return originalName;} public void setOriginalName(String v){originalName=v;} public String getProducer(){return producer;} public void setProducer(String v){producer=v;} public String getWineType(){return wineType;} public void setWineType(String v){wineType=v;} public String getCountry(){return country;} public void setCountry(String v){country=v;} public String getRegion(){return region;} public void setRegion(String v){region=v;} public String getAppellation(){return appellation;} public void setAppellation(String v){appellation=v;} public String getCharacteristics(){return characteristics;} public void setCharacteristics(String v){characteristics=v;} public String getSweetnessCategory(){return sweetnessCategory;} public void setSweetnessCategory(String v){sweetnessCategory=v;} public BigDecimal getReferencePrice(){return referencePrice;} public void setReferencePrice(BigDecimal v){referencePrice=v;} public boolean isDeleted(){return deleted;} public void setDeleted(boolean v){deleted=v;}
}
