package com.vintact.vintact.controller;
import com.vintact.vintact.domain.Wine;
import com.vintact.vintact.service.WineService;
import org.springframework.stereotype.Controller; import org.springframework.ui.Model; import org.springframework.web.bind.annotation.*;
import org.springframework.context.annotation.Profile;
import java.util.List; import java.util.Set; import java.util.stream.Collectors;
@Controller @Profile("legacy") @RequestMapping("/legacy-recommendations") public class RecommendationController {
 private final WineService service;
 public RecommendationController(WineService s){service=s;}
 @GetMapping public String recommend(@RequestParam(required=false) String name,@RequestParam(required=false) String producer,@RequestParam(required=false) String country,@RequestParam(required=false) String taste,@RequestParam(required=false) Integer budget,Model m){
  List<Wine> all=service.search(null); String nameKeyword=normalize(name),producerKeyword=normalize(producer),countryKeyword=normalize(country),tasteKeyword=normalize(taste); boolean sweetnessQuery=isSweetnessLabel(taste); boolean hasCriteria=!nameKeyword.isBlank()||!producerKeyword.isBlank()||!countryKeyword.isBlank()||!tasteKeyword.isBlank()||budget!=null;
  List<Wine> result=all.stream().filter(w->nameKeyword.isBlank()||contains(w.getName(),nameKeyword)).filter(w->producerKeyword.isBlank()||contains(w.getProducer(),producerKeyword)).filter(w->countryKeyword.isBlank()||contains(w.getCountry(),countryKeyword)).filter(w->tasteKeyword.isBlank()||(sweetnessQuery?taste.equals(w.getSweetnessCategory()):contains(w.getName(),tasteKeyword)||contains(w.getCharacteristics(),tasteKeyword))).filter(w->budget==null||(w.getReferencePrice()!=null&&w.getReferencePrice().intValue()<=budget)).toList(); if(!hasCriteria)result=all;
  Set<Long> resultIds=result.stream().map(Wine::getId).collect(Collectors.toSet()); m.addAttribute("results",result);m.addAttribute("allWines",all);m.addAttribute("resultIds",resultIds);m.addAttribute("name",name);m.addAttribute("producer",producer);m.addAttribute("country",country);m.addAttribute("taste",taste);m.addAttribute("budget",budget);m.addAttribute("hasCriteria",hasCriteria);return "recommendations/list-name-search";
 }
 private String normalize(String v){return v==null?"":v.trim().toLowerCase();} private boolean isSweetnessLabel(String v){return "甘口".equals(v)||"やや甘口".equals(v)||"やや辛口".equals(v)||"辛口".equals(v);} private boolean contains(String v,String k){return v!=null&&v.toLowerCase().contains(k);}
}
