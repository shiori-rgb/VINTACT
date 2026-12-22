package com.vintact.vintact.domain;

import jakarta.validation.constraints.NotBlank;

public class Customer {
    private Long id;
    @NotBlank(message = "お客様名を入力してください")
    private String managementName;
    private String managementCode;
    private String knowledgeLevel;
    private String interestLevel;
    private Integer registeredGuestCount;
    private Long usualPriceMin;
    private Long usualPriceMax;
    private String explicitPreferences;
    private String memo;
    private boolean deleted;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getManagementName() { return managementName; }
    public void setManagementName(String managementName) { this.managementName = managementName; }
    public String getManagementCode() { return managementCode; }
    public void setManagementCode(String managementCode) { this.managementCode = managementCode; }
    public String getKnowledgeLevel() { return knowledgeLevel; }
    public void setKnowledgeLevel(String knowledgeLevel) { this.knowledgeLevel = knowledgeLevel; }
    public String getInterestLevel() { return interestLevel; }
    public void setInterestLevel(String interestLevel) { this.interestLevel = interestLevel; }
    public Integer getRegisteredGuestCount() { return registeredGuestCount; }
    public void setRegisteredGuestCount(Integer registeredGuestCount) { this.registeredGuestCount = registeredGuestCount; }
    public Long getUsualPriceMin() { return usualPriceMin; }
    public void setUsualPriceMin(Long usualPriceMin) { this.usualPriceMin = usualPriceMin; }
    public Long getUsualPriceMax() { return usualPriceMax; }
    public void setUsualPriceMax(Long usualPriceMax) { this.usualPriceMax = usualPriceMax; }
    public String getExplicitPreferences() { return explicitPreferences; }
    public void setExplicitPreferences(String explicitPreferences) { this.explicitPreferences = explicitPreferences; }
    public String getMemo() { return memo; }
    public void setMemo(String memo) { this.memo = memo; }
    public boolean isDeleted() { return deleted; }
    public void setDeleted(boolean deleted) { this.deleted = deleted; }
}
