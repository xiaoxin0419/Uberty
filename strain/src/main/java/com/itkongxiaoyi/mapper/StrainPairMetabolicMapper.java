package com.itkongxiaoyi.mapper;

import com.itkongxiaoyi.entity.StrainPairMetabolicScore;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface StrainPairMetabolicMapper {
    List<StrainPairMetabolicScore> findWithinNumbers(@Param("numbers") List<Long> numbers);
}
