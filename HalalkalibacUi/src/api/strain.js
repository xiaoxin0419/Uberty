import request from '@/utils/request'

// 分页条件查询菌株信息
export const queryPageApi = (scientificName, strainNumber, strainId, page, pageSize, domain, phylum, classField, order, family, genus, species, gramStain, cellShape, motility, oxygenTolerance, country, continent, isolationSourceLevel1, isolationSourceLevel2, isolationSourceLevel3, sampleType, samplingDate, geographicLocation, countryIso3Code, latitude, longitude) => {
  // 构建查询参数
  let params = `scientificName=${scientificName}&strainNumber=${strainNumber}&strainId=${strainId}&page=${page}&pageSize=${pageSize}`
  
  // 添加可选参数
  if (domain) params += `&domain=${domain}`
  if (phylum) params += `&phylum=${phylum}`
  if (classField) params += `&classField=${classField}`
  if (order) params += `&order=${order}`
  if (family) params += `&family=${family}`
  if (genus) params += `&genus=${genus}`
  if (species) params += `&species=${species}`
  if (gramStain) params += `&gramStain=${gramStain}`
  if (cellShape) params += `&cellShape=${cellShape}`
  if (motility) params += `&motility=${motility}`
  if (oxygenTolerance) params += `&oxygenTolerance=${oxygenTolerance}`
  if (country) params += `&country=${country}`
  if (continent) params += `&continent=${continent}`
  if (isolationSourceLevel1) params += `&isolationSourceLevel1=${isolationSourceLevel1}`
  if (isolationSourceLevel2) params += `&isolationSourceLevel2=${isolationSourceLevel2}`
  if (isolationSourceLevel3) params += `&isolationSourceLevel3=${isolationSourceLevel3}`
  if (sampleType) params += `&sampleType=${sampleType}`
  if (samplingDate) params += `&samplingDate=${samplingDate}`
  if (geographicLocation) params += `&geographicLocation=${geographicLocation}`
  if (countryIso3Code) params += `&countryIso3Code=${countryIso3Code}`
  if (latitude) params += `&latitude=${latitude}`
  if (longitude) params += `&longitude=${longitude}`
  
  return request.get(`/api/strain/page?${params}`)
}

;