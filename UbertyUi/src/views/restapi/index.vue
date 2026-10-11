<script>
export default { name: "RestApiPage" };
</script>

<script setup>
const groups = [
  {
    id: "strains",
    title: "Strain search & export",
    endpoints: [
      {
        method: "GET",
        path: "/api/strain/page",
        description: "Search strain records with pagination.",
        params: [
          ["page", "integer", "Optional. Default: 1."],
          ["pageSize", "integer", "Optional. Default: 10."],
          [
            "strainId",
            "string",
            "Exact match on the strain number (number), not the database primary key.",
          ],
          [
            "scientificName, strainNumber",
            "string",
            "Partial match on scientific name or alternative strain number.",
          ],
          [
            "domain, phylum, classField, order, family, genus, species",
            "string",
            "Partial match on taxonomic fields.",
          ],
          [
            "isolationSourceLevel1, isolationSourceLevel2, isolationSourceLevel3",
            "string",
            "Exact match on each selected isolation source level.",
          ],
          ["ismodel", "integer", "Optional model flag."],
        ],
        notes: [],
        example: "GET /api/strain/page?strainId=1&page=1&pageSize=10",
        response: "JSON; data contains total and rows.",
      },
      {
        method: "POST",
        path: "/api/strain/advanced",
        description:
          "Combine search conditions using AND within a group and OR between groups.",
        params: [
          [
            "page, pageSize",
            "integer",
            "Optional pagination. Defaults: 1 and 10.",
          ],
          [
            "queryGroups",
            "array of arrays",
            "JSON body. Each condition contains field, operator and value.",
          ],
          [
            "strainId",
            "string",
            "Exact match on the strain number (number), not the database primary key.",
          ],
          [
            "scientificName, strainNumber",
            "string",
            "Partial match on scientific name or alternative strain number.",
          ],
          [
            "domain, phylum, classField, order, family, genus, species",
            "string",
            "Partial match on taxonomic fields.",
          ],
          [
            "isolationSourceLevel1, isolationSourceLevel2, isolationSourceLevel3",
            "string",
            "Exact match on each selected isolation source level.",
          ],
          ["ismodel", "integer", "Optional model flag."],
        ],
        notes: [
          "Send Content-Type: application/json. Up to 10 non-empty groups and 50 conditions in total.",
          "Operators: contains, notContains, equals, notEquals, startsWith, isEmpty, notEmpty. Use equals for an exact strainId condition.",
          "Additional condition fields: fullScientificName, dsmNumber, genomeSequencesInsdcAccession, genomeSequencesAssemblyLevel. ismodel is a top-level filter, not a condition field.",
          "Each condition value may contain up to 500 characters. A value is required except for isEmpty and notEmpty.",
        ],
        example:
          '{\n  "page": 1,\n  "pageSize": 10,\n  "queryGroups": [\n    [\n      {\n        "field": "strainId",\n        "operator": "equals",\n        "value": "1"\n      }\n    ]\n  ]\n}',
        response: "JSON; data contains total and rows.",
      },
      {
        method: "GET",
        path: "/api/strain/export",
        description:
          "Download all strains matching the supplied filters as an Excel workbook.",
        params: [
          [
            "strainId",
            "string",
            "Exact match on the strain number (number), not the database primary key.",
          ],
          [
            "scientificName, strainNumber",
            "string",
            "Partial match on scientific name or alternative strain number.",
          ],
          [
            "domain, phylum, classField, order, family, genus, species",
            "string",
            "Partial match on taxonomic fields.",
          ],
          [
            "isolationSourceLevel1, isolationSourceLevel2, isolationSourceLevel3",
            "string",
            "Exact match on each selected isolation source level.",
          ],
          ["ismodel", "integer", "Optional model flag."],
        ],
        notes: [
          "Uses the same filters as strain search. Pagination does not limit the export.",
          "Without filters, exports all records. With no matches, returns a workbook containing headers only.",
          "The workbook keeps the existing 28-column import/export layout; database id, number and DSM number are not separate columns.",
        ],
        example: "GET /api/strain/export?scientificName=DSM%2021500",
        response:
          "Binary .xlsx attachment (application/vnd.openxmlformats-officedocument.spreadsheetml.sheet).",
      },
      {
        method: "GET",
        path: "/api/strain/isolation-sources",
        description: "Get linked isolation source options for the search form.",
        params: [
          [
            "level1, level2, level3",
            "string",
            "Optional selected isolation source values.",
          ],
        ],
        notes: [
          "Each option list is constrained by the other two selected levels.",
        ],
        example: null,
        response:
          "JSON; data contains level1, level2, level3, matchedCount and uniqueSource.",
      },
    ],
  },
  {
    id: "statistics",
    title: "Statistics & taxonomy",
    endpoints: [
      {
        method: "GET",
        path: "/api/statistics",
        description: "Get strain totals and distinct taxonomic counts.",
        params: [],
        notes: [],
        example: null,
        response: "JSON: { code, msg, data }",
      },
      {
        method: "GET",
        path: "/api/registry/taxonomy",
        description: "Get taxonomic distributions.",
        params: [],
        notes: [],
        example: null,
        response: "JSON: { code, msg, data }",
      },
      {
        method: "GET",
        path: "/api/statistics/environment",
        description: "Get crop tolerance and soil property records.",
        params: [],
        notes: [],
        example: null,
        response: "JSON: { code, msg, data }",
      },
    ],
  },
  {
    id: "syncom",
    title: "SynCom design",
    endpoints: [
      {
        method: "GET",
        path: "/syncom/meta",
        description: "Get available provinces and crop reference records.",
        params: [],
        notes: [],
        example: null,
        response: "JSON; data contains provinces and crops.",
      },
      {
        method: "GET",
        path: "/syncom/cities",
        description: "Get city options.",
        params: [["province", "string", "Optional province filter."]],
        notes: [],
        example: null,
        response: "JSON: { code, msg, data }",
      },
      {
        method: "GET",
        path: "/syncom/soil-types",
        description: "Get soil types and property records.",
        params: [["province, city", "string", "Optional regional filters."]],
        notes: [],
        example: null,
        response: "JSON: { code, msg, data }",
      },
      {
        method: "POST",
        path: "/syncom/recommend",
        description:
          "Generate strain rankings, candidate communities and metabolic network results.",
        params: [
          [
            "ph",
            "number",
            "Target pH, from 0 to 14. May be omitted only when a pH can be resolved from the selected region.",
          ],
          [
            "salinity",
            "number",
            "Required. Nonnegative soil salinity in % (w/v), not dS/m.",
          ],
          [
            "province, city, soilType",
            "string",
            "Optional region and soil selection for pH lookup.",
          ],
          ["crop", "string", "Optional crop reference."],
          [
            "randomSeed",
            "integer (64-bit)",
            "Optional reproducible search seed. Default: 20260927.",
          ],
        ],
        notes: [
          "Send Content-Type: application/json. Both a resolved pH and explicit salinity are required.",
          "Inspect code and msg for input validation failures, including when the HTTP status is 200.",
        ],
        example:
          '{\n  "ph": 7,\n  "salinity": 0.5,\n  "randomSeed": 20260927\n}',
        response: "JSON: { code, msg, data }",
      },
    ],
  },
  {
    id: "team",
    title: "Team information",
    endpoints: [
      {
        method: "GET",
        path: "/api/team/list",
        description: "Get the team member list.",
        params: [],
        notes: [],
        example: null,
        response: "JSON: { code, msg, data }",
      },
      {
        method: "GET",
        path: "/api/team/{id}",
        description: "Get a team member by database ID.",
        params: [["id", "integer", "Required path parameter: team member ID."]],
        notes: [],
        example: "GET /api/team/1",
        response: "JSON: { code, msg, data }",
      },
    ],
  },
];
</script>

<template>
  <div class="api-page" lang="en">
    <header class="api-header">
      <p class="eyebrow">DEVELOPER RESOURCES</p>
      <h1>Uberty REST API</h1>
      <p>
        Query strain data, export search results and design microbial
        communities.
      </p>
    </header>
    <aside class="usage-note" aria-label="API conventions">
      <p>
        <strong>Request paths:</strong> All paths below are relative to the
        backend service (local default: <code>http://localhost:8080</code>). Use
        the paths as listed; SynCom routes begin with <code>/syncom</code>.
      </p>
      <p>
        <strong>Responses:</strong> JSON endpoints return
        <code>{ code, msg, data }</code>. A code of <code>1</code> indicates
        success; <code>0</code> indicates an application error. Also check HTTP
        errors. Excel export returns a file.
      </p>
      <p>
        <strong>Parameters:</strong> GET parameters belong in the query string
        unless marked as path parameters. POST parameters belong in a JSON body.
      </p>
    </aside>
    <nav class="api-nav" aria-label="API sections">
      <a v-for="group in groups" :key="group.id" :href="`#api-${group.id}`">{{
        group.title
      }}</a>
    </nav>
    <section
      v-for="group in groups"
      :id="`api-${group.id}`"
      :key="group.id"
      class="api-group"
      :aria-labelledby="`heading-${group.id}`"
    >
      <h2 :id="`heading-${group.id}`">{{ group.title }}</h2>
      <article
        v-for="endpoint in group.endpoints"
        :key="endpoint.path"
        class="endpoint"
      >
        <h3 class="endpoint-title">
          <span class="method" :class="{ post: endpoint.method === 'POST' }">{{
            endpoint.method
          }}</span>
          <code>{{ endpoint.path }}</code>
        </h3>
        <p class="description">{{ endpoint.description }}</p>
        <details
          v-if="
            endpoint.params.length || endpoint.notes.length || endpoint.example
          "
          class="endpoint-details"
        >
          <summary>Parameters &amp; example</summary>
          <div v-if="endpoint.params.length" class="table-scroll">
            <table>
              <caption class="sr-only">
                Parameters for
                {{
                  endpoint.method
                }}
                {{
                  endpoint.path
                }}
              </caption>
              <thead>
                <tr>
                  <th scope="col">Parameter</th>
                  <th scope="col">Type</th>
                  <th scope="col">Description</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="param in endpoint.params" :key="param[0]">
                  <th scope="row">
                    <code>{{ param[0] }}</code>
                  </th>
                  <td>{{ param[1] }}</td>
                  <td>{{ param[2] }}</td>
                </tr>
              </tbody>
            </table>
          </div>
          <ul v-if="endpoint.notes.length">
            <li v-for="note in endpoint.notes" :key="note">{{ note }}</li>
          </ul>
          <pre v-if="endpoint.example"><code>{{ endpoint.example }}</code></pre>
        </details>
        <p v-else class="no-params">Parameters: None.</p>
        <p class="response">
          <strong>Response:</strong> {{ endpoint.response }}
        </p>
      </article>
    </section>
  </div>
</template>

<style scoped>
.api-page {
  box-sizing: border-box;
  max-width: 1120px;
  padding: 36px 32px 60px;
  margin: 0 auto;
  color: #293c35;
  font-family: Arial, "Helvetica Neue", sans-serif;
  line-height: 1.65;
}
.api-header {
  margin-bottom: 24px;
}
.eyebrow {
  color: #64796c;
  font-size: 11px;
  letter-spacing: 1.6px;
}
h1 {
  margin: 6px 0 8px;
  font-size: 32px;
  font-weight: 600;
}
.api-header > p:last-child {
  color: #65756c;
}
.usage-note {
  padding: 18px 22px;
  background: #eef3ef;
  border: 1px solid #dce5de;
  border-left: 3px solid #547b65;
  font-size: 13px;
}
.usage-note p + p {
  margin-top: 10px;
}
.api-nav {
  display: flex;
  flex-wrap: wrap;
  gap: 12px 24px;
  padding: 20px 0;
  border-bottom: 1px solid #dce5de;
}
.api-nav a {
  color: #246857;
  font-size: 14px;
  text-underline-offset: 4px;
}
.api-group {
  scroll-margin-top: 24px;
  margin-top: 32px;
}
h2 {
  font-size: 21px;
  margin: 0 0 16px;
  font-weight: 600;
}
.endpoint {
  padding: 20px 24px;
  background: #fff;
  border: 1px solid #dce5de;
  border-radius: 4px;
  margin-bottom: 14px;
}
.endpoint-title {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  margin: 0;
  font-size: 15px;
  font-weight: 500;
}
.endpoint-title code {
  overflow-wrap: anywhere;
}
.method {
  padding: 2px 8px;
  border: 1px solid #c9ded1;
  border-radius: 3px;
  color: #286748;
  background: #edf5ef;
  font-size: 11px;
  font-weight: 600;
}
.method.post {
  background: #f6f1e7;
  border-color: #e4d7b8;
  color: #805f25;
}
.description {
  margin: 10px 0;
  font-size: 14px;
}
.endpoint-details {
  font-size: 13px;
}
summary {
  cursor: pointer;
  color: #246857;
  padding: 5px 0;
}
summary:focus-visible,
a:focus-visible {
  outline: 2px solid #547b65;
  outline-offset: 3px;
}
.table-scroll {
  overflow-x: auto;
  margin-top: 12px;
}
table {
  border-collapse: collapse;
  width: 100%;
  font-size: 12px;
  text-align: left;
}
th,
td {
  padding: 10px 12px;
  border: 1px solid #e1e7e2;
  vertical-align: top;
}
thead th {
  background: #f4f7f4;
  font-weight: 600;
}
tbody th {
  width: 34%;
  font-weight: 400;
  overflow-wrap: anywhere;
}
ul {
  padding-left: 20px;
  margin: 14px 0;
}
li + li {
  margin-top: 6px;
}
pre {
  padding: 14px;
  margin-top: 12px;
  background: #f5f7f6;
  border: 1px solid #e1e7e2;
  overflow-x: auto;
  font-size: 12px;
  line-height: 1.7;
}
.response,
.no-params {
  margin-top: 10px;
  font-size: 12px;
  color: #617168;
  overflow-wrap: anywhere;
}
.sr-only {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
  border: 0;
}
@media (max-width: 600px) {
  .api-page {
    padding: 24px 16px 40px;
  }
  .endpoint {
    padding: 16px;
  }
  h1 {
    font-size: 27px;
  }
  th,
  td {
    padding: 8px;
  }
}
</style>
