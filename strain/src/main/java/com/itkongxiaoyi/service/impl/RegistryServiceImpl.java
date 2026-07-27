package com.itkongxiaoyi.service.impl;

import com.itkongxiaoyi.entity.TaxonomyData;
import com.itkongxiaoyi.entity.TaxonomyItem;
import com.itkongxiaoyi.mapper.RegistryMapper;
import com.itkongxiaoyi.service.IRegistryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class RegistryServiceImpl implements IRegistryService {
    @Autowired
    private RegistryMapper registryMapper;

    @Override
    public TaxonomyData getTaxonomyData() {
        TaxonomyData data = new TaxonomyData();
        data.setTotalStrains(registryMapper.countAll());
        data.setPhylumCount(registryMapper.countPhylumDistinct());
        data.setClassCount(registryMapper.countClassDistinct());
        data.setOrderCount(registryMapper.countOrderDistinct());
        data.setFamilyCount(registryMapper.countFamilyDistinct());
        data.setGenusCount(registryMapper.countGenusDistinct());
        data.setSpeciesCount(registryMapper.countSpeciesDistinct());
        data.setPhylum(registryMapper.countByPhylum());
        data.setClassLevel(registryMapper.countByClass());
        data.setOrder(registryMapper.countByOrder());
        data.setFamily(registryMapper.countByFamily());
        data.setGenus(registryMapper.countByGenus());
        data.setSpecies(registryMapper.countBySpecies());

        List<TaxonomyItem> typeStrains = new ArrayList<>();
        typeStrains.add(new TaxonomyItem("Type Strain", registryMapper.countTypeStrainsYes()));
        typeStrains.add(new TaxonomyItem("Non-type Strain", registryMapper.countTypeStrainsNo()));
        data.setTypeStrains(typeStrains);
        return data;
    }
}
