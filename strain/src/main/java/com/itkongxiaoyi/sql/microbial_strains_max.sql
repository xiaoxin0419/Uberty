/*
 Navicat Premium Dump SQL

 Source Server         : localhost_3306
 Source Server Type    : MySQL
 Source Server Version : 80046 (8.0.46)
 Source Host           : localhost:3306
 Source Schema         : halalkalibac

 Target Server Type    : MySQL
 Target Server Version : 80046 (8.0.46)
 File Encoding         : 65001

 Date: 24/07/2026 17:06:15
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for contact
-- ----------------------------
DROP TABLE IF EXISTS `contact`;
CREATE TABLE `contact`  (
                            `id` int NOT NULL AUTO_INCREMENT,
                            `email` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '邮箱',
                            PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '邮箱' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for crop_tolerance_info
-- ----------------------------
DROP TABLE IF EXISTS `crop_tolerance_info`;
CREATE TABLE `crop_tolerance_info`  (
                                        `id` int NOT NULL AUTO_INCREMENT,
                                        `crop_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '作物名称（如：欧洲盐角草、克拉草）',
                                        `scientific_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '学名（如：Leptochloa fusca）',
                                        `crop_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '类型（如：多年生、一年生）',
                                        `usage_purpose` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '用途（如：饲料、木材, 蜂蜜, 水果）',
                                        `salt_tolerance` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '耐盐性（如：中等、耐受、盐生植物）',
                                        `salinity_threshold_raw` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '盐度阈值原始文本 (dS/m)，直接存Excel原文，如 \"8.8\", \"20-22\", \"--\"',
                                        `salinity_threshold_min` decimal(5, 2) NULL DEFAULT NULL COMMENT '盐度阈值最小值 (解析后的数字，方便后期数值比对查询)',
                                        `salinity_threshold_max` decimal(5, 2) NULL DEFAULT NULL COMMENT '盐度阈值最大值 (解析后的数字，若为单值则等于min)',
                                        `drought_heat_tol` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '耐旱耐热性（如：耐受、低、耐热）',
                                        PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 73 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '作物耐盐耐旱耐热属性表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for microbial_strains_pro
-- ----------------------------
DROP TABLE IF EXISTS `microbial_strains_pro`;
CREATE TABLE `microbial_strains_pro`  (
                                          `id` int NOT NULL AUTO_INCREMENT,
                                          `number` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '自己本库存的菌株编号',
                                          `scientific_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '菌株名称',
                                          `dsm-number` int NULL DEFAULT NULL COMMENT 'dsm的菌株编号',
                                          `strain_number` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '其他重要库中的菌株编号',
                                          `type_strain` tinyint NULL DEFAULT NULL COMMENT '是否为模式菌株（1是，0否）',
                                          `domain` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '域',
                                          `phylum` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '门',
                                          `class` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '纲',
                                          `order` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '目',
                                          `family` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '科',
                                          `genus` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '属',
                                          `species` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '种',
                                          `full_scientific_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '完整科学名称',
                                          `ph_optimum_min` decimal(4, 2) NULL DEFAULT NULL COMMENT '最佳pH最小值',
                                          `ph_optimum_max` decimal(4, 2) NULL DEFAULT NULL COMMENT '最佳pH最大值',
                                          `ph_growth_min` decimal(4, 2) NULL DEFAULT NULL COMMENT '生长pH范围最小值',
                                          `ph_growth_max` decimal(4, 2) NULL DEFAULT NULL COMMENT '生长pH范围最大值',
                                          `ph_range_type` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'pH耐受类型（如嗜碱菌、嗜酸菌）',
                                          `salt_optimum_min` decimal(5, 2) NULL DEFAULT NULL COMMENT '最佳盐度最小值 (%, w/v)',
                                          `salt_optimum_max` decimal(5, 2) NULL DEFAULT NULL COMMENT '最佳盐度最大值 (%, w/v)',
                                          `salt_growth_min` decimal(5, 2) NULL DEFAULT NULL COMMENT '生长盐度范围最小值 (%, w/v)',
                                          `salt_growth_max` decimal(5, 2) NULL DEFAULT NULL COMMENT '生长盐度范围最大值 (%, w/v)',
                                          `isolation_source_level_1` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '一级分类来源',
                                          `isolation_source_level_2` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '二级分类来源',
                                          `isolation_source_level_3` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '三级分类来源',
                                          `genome_sequences_insdc_accession` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'INSDC登录号',
                                          `insdc_accession_link` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'INSDC登录号链接',
                                          `Genome sequences Assembly level` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '基因组序列组装水平',
                                          PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 7439 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '菌株信息详情表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for soil_properties_info
-- ----------------------------
DROP TABLE IF EXISTS `soil_properties_info`;
CREATE TABLE `soil_properties_info`  (
                                         `id` int NOT NULL AUTO_INCREMENT,
                                         `region_code` int NULL DEFAULT NULL COMMENT '地区编号（对应Excel第一列）',
                                         `province` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '省份（如：福建）',
                                         `city` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '城市（如：漳州、泉州）',
                                         `soil_type_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '土种名称（如：青底灰泥田、泥赤土）',
                                         `land_use` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '土地利用（如：水田、旱地, 果园）',
                                         `default_ph_range` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '默认pH区间字符串（如：4.7-6.3，直接对应Excel）',
                                         `ph_min` decimal(4, 2) NULL DEFAULT NULL COMMENT '最小pH值（建议导入时将字符串拆分存入此字段）',
                                         `ph_max` decimal(4, 2) NULL DEFAULT NULL COMMENT '最大pH值（建议导入时将字符串拆分存入此字段）',
                                         PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1648 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '地区土壤类型及pH属性表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for team_members
-- ----------------------------
DROP TABLE IF EXISTS `team_members`;
CREATE TABLE `team_members`  (
                                 `id` int NOT NULL AUTO_INCREMENT,
                                 `name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '成员名字',
                                 `position` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '职位',
                                 `responsibility` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '负责的方面',
                                 `is_main` int NOT NULL DEFAULT 0 COMMENT '是否为项目的主负责人（1是主负责人，0不是）',
                                 PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 8 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '人员信息' ROW_FORMAT = DYNAMIC;

SET FOREIGN_KEY_CHECKS = 1;
