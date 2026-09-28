package com.itkongxiaoyi.mapper;

import com.itkongxiaoyi.entity.StrainPairMetabolicScore;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/** 阶段3只读访问：一次查询两端均位于候选number集合内的所有菌对。 */
@Mapper
public interface StrainPairMetabolicMapper {
    List<StrainPairMetabolicScore> findWithinNumbers(@Param("numbers") List<Long> numbers);
}
