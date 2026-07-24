package com.itkongxiaoyi.service.impl;

import com.itkongxiaoyi.entity.AdditionalChartsData;
import com.itkongxiaoyi.entity.CellFeaturesData;
import com.itkongxiaoyi.entity.IsolationSourceNode;
import com.itkongxiaoyi.entity.TaxonomyData;
import com.itkongxiaoyi.entity.TaxonomyItem;
import com.itkongxiaoyi.mapper.RegistryMapper;
import com.itkongxiaoyi.service.IRegistryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.ArrayList;
import java.util.List;

@Service
public class RegistryServiceImpl implements IRegistryService {
    
    @Autowired
    private RegistryMapper registryMapper;
    
    @Override
    public TaxonomyData getTaxonomyData() {
        TaxonomyData data = new TaxonomyData();
        
        // 总Strains数量
        data.setTotalStrains(registryMapper.countAll());
        
        // 各分类级别的统计
        data.setPhylumCount(registryMapper.countPhylumDistinct());
        data.setClassCount(registryMapper.countClassDistinct());
        data.setOrderCount(registryMapper.countOrderDistinct());
        data.setFamilyCount(registryMapper.countFamilyDistinct());
        data.setGenusCount(registryMapper.countGenusDistinct());
        data.setSpeciesCount(registryMapper.countSpeciesDistinct());
        
        // 各分类级别的详细数据
        data.setPhylum(registryMapper.countByPhylum());
        data.setClassLevel(registryMapper.countByClass());
        data.setOrder(registryMapper.countByOrder());
        data.setFamily(registryMapper.countByFamily());
        data.setGenus(registryMapper.countByGenus());
        data.setSpecies(registryMapper.countBySpecies());
        
        // Type Strains: 饼图数据（模式菌株 vs 非模式菌株）
        List<TaxonomyItem> typeStrainsData = new ArrayList<>();
        int typeStrainsYes = registryMapper.countTypeStrainsYes();
        int typeStrainsNo = registryMapper.countTypeStrainsNo();
        typeStrainsData.add(new TaxonomyItem("Type Strain", typeStrainsYes));
        typeStrainsData.add(new TaxonomyItem("Non-type Strain", typeStrainsNo));
        data.setTypeStrains(typeStrainsData);
        
        return data;
    }
    
    @Override
    public CellFeaturesData getCellFeaturesData() {
        CellFeaturesData data = new CellFeaturesData();
        
        // 总特征数量
        data.setTotalFeatures(registryMapper.countCellFeatures());
        
        // 分布数据
        data.setCellLength(registryMapper.countCellLengthDistribution());
        data.setCellWidth(registryMapper.countCellWidthDistribution());
        data.setColonySize(registryMapper.countColonySizeDistribution());
        
        // 分类数据
        data.setGramStain(registryMapper.countGramStain());
        data.setMotility(registryMapper.countMotility());
        data.setSporeFormation(registryMapper.countSporeFormation());
        data.setCellShape(registryMapper.countCellShape());
        data.setFlagellaArrangement(registryMapper.countFlagellaArrangement());
        
        return data;
    }
    
    @Override
    public AdditionalChartsData getAdditionalChartsData() {
        AdditionalChartsData data = new AdditionalChartsData();
        
        // Isolation Source旭日图数据
        data.setIsolationSourceData(buildIsolationSourceData());
        
        // Country Map数据
        data.setCountryData(registryMapper.countByCountry());
        
        // Oxygen Tolerance数据
        data.setOxygenTolerance(registryMapper.countOxygenTolerance());
        
        return data;
    }
    
    /**
     * 构建Isolation Source层级数据
     */
    private List<IsolationSourceNode> buildIsolationSourceData() {
        List<IsolationSourceNode> result = new ArrayList<>();
        
        // 获取一级分类
        List<TaxonomyItem> level1List = registryMapper.countIsolationSourceLevel1();
        
        for (TaxonomyItem level1 : level1List) {
            // 清理名称中的换行符和空格
            String level1Name = cleanName(level1.getName());
            IsolationSourceNode level1Node = new IsolationSourceNode(level1Name, level1.getValue());
            
            List<TaxonomyItem> level2List = registryMapper.countIsolationSourceLevel2ByLevel1(level1.getName());
            
            // 构建二级子节点
            List<IsolationSourceNode> childNodes = new ArrayList<>();
            for (TaxonomyItem level2 : level2List) {
                String level2Name = cleanName(level2.getName());
                IsolationSourceNode level2Node = new IsolationSourceNode(level2Name, level2.getValue());
                
                // 获取三级分类
                List<TaxonomyItem> level3List = registryMapper.countIsolationSourceLevel3ByLevel2(level2.getName());
                if (!level3List.isEmpty()) {
                    List<IsolationSourceNode> grandchildren = new ArrayList<>();
                    for (TaxonomyItem level3 : level3List) {
                        String level3Name = cleanName(level3.getName());
                        grandchildren.add(new IsolationSourceNode(level3Name, level3.getValue()));
                    }
                    level2Node.setChildren(grandchildren);
                }
                childNodes.add(level2Node);
            }
            
            if (!childNodes.isEmpty()) {
                level1Node.setChildren(childNodes);
            }
            result.add(level1Node);
        }
        
        return result;
    }
    
    /**
     * 清理名称中的换行符和多余空格
     */
    private String cleanName(String name) {
        if (name == null) return "";
        return name.replaceAll("[\\n\\r\\s]+", " ").trim();
    }
}
