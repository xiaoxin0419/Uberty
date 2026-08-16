package com.itkongxiaoyi.mapper;

import com.itkongxiaoyi.entity.MicrobialStrainPro;
import com.itkongxiaoyi.entity.StrainQueryParam;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface StrainMapper {
    List<MicrobialStrainPro> list(StrainQueryParam param);

    /** 一级隔离源（去重、按字母升序），可选按二级/三级反查父级 */
    List<String> findDistinctLevel1(@Param("level2") String level2,
                                    @Param("level3") String level3);

    /** 二级隔离源（按一级过滤、去重） */
    List<String> findDistinctLevel2(@Param("level1") String level1,
                                    @Param("level3") String level3);

    /** 三级隔离源（按一级+二级过滤、去重） */
    List<String> findDistinctLevel3(@Param("level1") String level1,
                                    @Param("level2") String level2);
}
