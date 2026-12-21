package com.vintact.vintact.domain;

public class WineTalk {
    private Long id;
    private Long wineId;
    private String talkText;
    private Integer sortOrder;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getWineId() { return wineId; }
    public void setWineId(Long wineId) { this.wineId = wineId; }
    public String getTalkText() { return talkText; }
    public void setTalkText(String talkText) { this.talkText = talkText; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
