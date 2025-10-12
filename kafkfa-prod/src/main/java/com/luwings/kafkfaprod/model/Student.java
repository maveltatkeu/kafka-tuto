package com.luwings.kafkfaprod.model;

import lombok.Data;

@Data
public class Student {
  private String id;
  private String firstNname;
  private String lastNname;
  private String email;
  private int mark;

  @Override
  public String toString() {
    return "STUDENT - ID:"+id+" - NAME:"+firstNname+" - EMAIL:"+email+" - MARK:"+mark;
  }
}
