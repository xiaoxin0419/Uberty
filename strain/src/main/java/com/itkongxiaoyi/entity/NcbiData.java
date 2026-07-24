package com.itkongxiaoyi.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class NcbiData {
    private Integer id;
    private String assemblyAccession;
    private String strainDepositNumber;
}
