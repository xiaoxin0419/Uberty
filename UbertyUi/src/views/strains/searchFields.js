export const fieldGroups = [
  { label: 'Name & identifiers', fields: [
    ['scientificName', 'Scientific name'], ['fullScientificName', 'Full scientific name'],
    ['strainId', 'Strain ID'], ['strainNumber', 'Strain number'], ['dsmNumber', 'DSM number']
  ] },
  { label: 'Taxonomy', fields: [
    ['domain', 'Domain'], ['phylum', 'Phylum'], ['classField', 'Class'],
    ['order', 'Order'], ['family', 'Family'], ['genus', 'Genus'], ['species', 'Species']
  ] },
  { label: 'Isolation source', fields: [
    ['isolationSourceLevel1', 'Isolation source · Level 1'],
    ['isolationSourceLevel2', 'Isolation source · Level 2'],
    ['isolationSourceLevel3', 'Isolation source · Level 3']
  ] },
  { label: 'Genome', fields: [
    ['genomeSequencesInsdcAccession', 'INSDC accession'],
    ['genomeSequencesAssemblyLevel', 'Assembly level']
  ] }
]

export const searchFields = fieldGroups.flatMap(group => group.fields)
export const operators = [
  ['contains', 'contains'], ['equals', 'equals'], ['startsWith', 'starts with'],
  ['notContains', 'does not contain'], ['notEquals', 'does not equal'],
  ['isEmpty', 'is empty'], ['notEmpty', 'is not empty']
]
export const needsValue = operator => !['isEmpty', 'notEmpty'].includes(operator)

export function validateGroups(groups) {
  if (!Array.isArray(groups) || groups.length > 10) throw new Error('Use at most 10 OR groups.')
  let count = 0
  return groups.map(group => {
    if (!Array.isArray(group) || !group.length) throw new Error('Each group needs a condition.')
    return group.map(condition => {
      if (++count > 50) throw new Error('Use at most 50 conditions.')
      if (!condition || !searchFields.some(([key]) => key === condition.field)) {
        throw new Error('Choose a field for every condition.')
      }
      if (!operators.some(([key]) => key === condition.operator)) throw new Error('Choose a valid operator.')
      const value = String(condition.value ?? '').trim()
      if (needsValue(condition.operator) && !value) throw new Error('Enter a value for every condition.')
      if (value.length > 500) throw new Error('Search values must not exceed 500 characters.')
      return { field: condition.field, operator: condition.operator, value }
    })
  })
}
