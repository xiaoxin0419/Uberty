package com.itkongxiaoyi.service;

import com.itkongxiaoyi.entity.PageBean;
import com.itkongxiaoyi.entity.StrainQueryParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * AI菌株查询工具
 * 让AI能够识别菌株名称并调用API查询
 */
@Service
public class StrainQueryFunction {

    @Autowired
    private StrainService strainService;

    /**
     * 从用户消息中提取菌株名称并查询
     * @param userMessage 用户输入的消息
     * @return 格式化后的查询结果
     */
    public String queryAndFormat(String userMessage) {
        try {
            // 简单提取可能的菌株名称（这里可以做得更智能）
            String searchTerm = extractStrainName(userMessage);
            
            if (searchTerm == null || searchTerm.isEmpty()) {
                return null;
            }

            // 检测语言
            boolean isEnglish = isEnglishInput(userMessage);

            // 构建查询参数
            StrainQueryParam param = new StrainQueryParam();
            param.setScientificName(searchTerm);
            param.setPage(1);
            param.setPageSize(5);

            // 调用Service查询
            PageBean pageBean = strainService.page(param);

            if (pageBean == null || pageBean.getRows() == null || pageBean.getRows().isEmpty()) {
                return isEnglish ? "No related strain information found" : "未找到相关菌株信息";
            }

            // 格式化结果 - 简洁易读的格式
            StringBuilder result = new StringBuilder();
            if (isEnglish) {
                result.append("### 📊 Query Results\n\n");
                result.append("Found **").append(pageBean.getTotal()).append("** strain record(s)\n\n");
            } else {
                result.append("### 📊 查询结果\n\n");
                result.append("找到 **").append(pageBean.getTotal()).append("** 条菌株记录\n\n");
            }

            int count = 1;
            for (Object row : pageBean.getRows()) {
                result.append("---\n\n");
                result.append(formatStrainInfo(row, count, isEnglish));
                result.append("\n");
                count++;
            }
            
            // 添加跳转到系统查看的链接
            result.append("---\n\n");
            if (isEnglish) {
                result.append("📋 **[View Details in System](http://localhost:5173/strains?scientificName=").append(encodeUrl(searchTerm)).append(")**");
            } else {
                result.append("📋 **[在系统中查看详情](http://localhost:5173/strains?scientificName=").append(encodeUrl(searchTerm)).append(")**");
            }

            return result.toString();

        } catch (Exception e) {
            return "Query failed: " + e.getMessage();
        }
    }
    
    /**
     * 检测输入是否为英文
     */
    private boolean isEnglishInput(String message) {
        if (message == null || message.trim().isEmpty()) {
            return false;
        }
        
        // 去除空格和标点
        String cleaned = message.replaceAll("\\s+", "")
                               .replaceAll("[^a-zA-Z\\u4e00-\\u9fa5]", "");
        
        if (cleaned.isEmpty()) {
            return false;
        }
        
        // 统计英文字母和中文字符数量
        int englishCount = 0;
        int chineseCount = 0;
        
        for (char c : cleaned.toCharArray()) {
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) {
                englishCount++;
            } else if (c >= '\u4e00' && c <= '\u9fa5') {
                chineseCount++;
            }
        }
        
        // 如果英文字母数量多于中文字符，认为是英文输入
        return englishCount > chineseCount;
    }

    /**
     * 从用户消息中提取菌株名称
     * 支持多种格式：学名（两个单词）、引号内、书名号内
     * 支持中英文混合
     */
    private String extractStrainName(String message) {
        if (message == null || message.trim().isEmpty()) {
            return null;
        }
        
        // 保存原始消息用于后续处理
        String originalMessage = message.trim();
        
        // 去除常见中英文词汇，保留可能的菌株名
        String cleaned = originalMessage.toLowerCase()
            // 中文常见词汇
            .replace("你知道", "")
            .replace("这个菌株吗", "")
            .replace("这个细菌吗", "")
            .replace("是什么", "")
            .replace("吗", "")
            // 英文常见词汇
            .replace("do you know", "")
            .replace("what is", "")
            .replace("what's", "")
            .replace("tell me about", "")
            .replace("information about", "")
            .replace("details of", "")
            .replace("details about", "")
            .replace("this strain", "")
            .replace("this bacteria", "")
            .replace("this bacterium", "")
            .replace("the strain", "")
            .replace("the bacteria", "")
            .replace("the bacterium", "")
            .replace("please", "")
            .replace("can you", "")
            .replace("could you", "")
            .replace("would you", "")
            // 标点符号
            .replace("?", "")
            .replace("？", "")
            .replace("!", "")
            .replace(".", "")
            .replace(",", "")
            .trim();
        
        // 尝试提取引号内的内容（中英文引号）
        if (originalMessage.contains("\"")) {
            int start = originalMessage.indexOf('"') + 1;
            int end = originalMessage.indexOf('"', start);
            if (end > start) {
                return originalMessage.substring(start, end).trim();
            }
        }
        
        // 尝试提取单引号内的内容
        if (originalMessage.contains("'")) {
            int start = originalMessage.indexOf('\'') + 1;
            int end = originalMessage.indexOf('\'', start);
            if (end > start) {
                return originalMessage.substring(start, end).trim();
            }
        }
        
        // 尝试提取书名号内的内容
        if (originalMessage.contains("《")) {
            int start = originalMessage.indexOf('《') + 1;
            int end = originalMessage.indexOf('》', start);
            if (end > start) {
                return originalMessage.substring(start, end).trim();
            }
        }
        
        // 使用正则表达式匹配学名格式（两个单词，首字母大写）
        // 学名格式：属名(Genus) + 种名(specific epithet)
        // 例如：Acetomicrobium mobile, Abyssibacter profundi
        java.util.regex.Pattern binomialPattern = java.util.regex.Pattern.compile(
            "\\b([A-Z][a-z]+)\\s+([a-z]+)\\b"
        );
        java.util.regex.Matcher matcher = binomialPattern.matcher(originalMessage);
        if (matcher.find()) {
            String genus = matcher.group(1);
            String species = matcher.group(2);
            // 确保不是常见英文单词
            if (!isCommonWord(genus) && !isCommonWord(species)) {
                return genus + " " + species;
            }
        }
        
        // 尝试匹配单个单词（可能是属名）
        java.util.regex.Pattern genusPattern = java.util.regex.Pattern.compile(
            "\\b([A-Z][a-z]{3,})\\b"
        );
        java.util.regex.Matcher genusMatcher = genusPattern.matcher(originalMessage);
        if (genusMatcher.find()) {
            String genus = genusMatcher.group(1);
            if (!isCommonWord(genus)) {
                return genus;
            }
        }
        
        // 如果清理后的内容不为空且看起来像是菌株名（包含字母和数字）
        if (!cleaned.isEmpty() && cleaned.length() < 100) {
            // 检查是否包含字母（可能是菌株编号如 KCTC 56783）
            if (cleaned.matches(".*[a-zA-Z].*")) {
                // 首字母大写格式化
                String[] words = cleaned.split("\\s+");
                StringBuilder result = new StringBuilder();
                for (int i = 0; i < words.length; i++) {
                    if (i > 0) result.append(" ");
                    String word = words[i];
                    if (word.length() > 0) {
                        result.append(word.substring(0, 1).toUpperCase());
                        if (word.length() > 1) {
                            result.append(word.substring(1));
                        }
                    }
                }
                return result.toString();
            }
        }
        
        return null;
    }
    
    /**
     * 检查是否为常见英文单词（避免误识别）
     */
    private boolean isCommonWord(String word) {
        String[] commonWords = {
            "The", "the", "And", "and", "For", "for", "Are", "are", "But", "but",
            "Not", "not", "You", "you", "All", "all", "Can", "can", "Had", "had",
            "Her", "her", "Was", "was", "One", "one", "Our", "our", "Out", "out",
            "Day", "day", "Get", "get", "Has", "has", "Him", "him", "His", "his",
            "How", "how", "Its", "its", "Man", "man", "New", "new", "Now", "now",
            "Old", "old", "See", "see", "Two", "two", "Way", "way", "Who", "who",
            "Boy", "boy", "Did", "did", "She", "she", "Use", "use", "Her", "her",
            "Say", "say", "She", "she", "Try", "try", "Let", "let", "Put", "put",
            "Say", "say", "She", "she", "Too", "too", "What", "what", "When", "when",
            "Where", "where", "Which", "which", "While", "while", "This", "this",
            "That", "that", "These", "these", "Those", "those", "With", "with",
            "From", "from", "They", "they", "Them", "them", "Their", "their",
            "There", "there", "Then", "then", "Than", "than", "Have", "have",
            "Been", "been", "Being", "being", "Were", "were", "Would", "would",
            "Could", "could", "Should", "should", "Will", "will", "Shall", "shall",
            "May", "may", "Might", "might", "Must", "must", "About", "about",
            "Over", "over", "Under", "under", "Again", "again", "Further", "further",
            "Here", "here", "Why", "why", "How", "how", "Know", "know", "Take",
            "take", "Make", "make", "Come", "come", "Came", "came", "Look", "look",
            "Want", "want", "Give", "give", "Work", "work", "Call", "call",
            "Try", "try", "Ask", "ask", "Need", "need", "Feel", "feel", "Seem",
            "seem", "Turn", "turn", "Hand", "hand", "Part", "part", "Place", "place",
            "Such", "such", "Each", "each", "Made", "made", "Live", "live", "Back",
            "back", "Good", "good", "Only", "only", "Year", "year", "Some", "some",
            "Come", "come", "Very", "very", "After", "after", "Most", "most",
            "Also", "also", "Well", "well", "Just", "just", "Name", "name",
            "Think", "think", "Help", "help", "Show", "show", "Play", "play",
            "Move", "move", "Both", "both", "Five", "five", "Once", "once",
            "Same", "same", "Each", "each", "Done", "done", "Open", "open",
            "Case", "case", "Show", "show", "Life", "life", "Even", "even",
            "Left", "left", "Late", "late", "Keep", "keep", "Call", "call",
            "Came", "came", "Need", "need", "Feel", "feel", "Seem", "seem",
            "Turn", "turn", "Hand", "hand", "High", "high", "Sure", "sure",
            "Upon", "upon", "Head", "head", "Help", "help", "Home", "home",
            "Side", "side", "Move", "move", "Both", "both", "Five", "five"
        };
        for (String common : commonWords) {
            if (common.equalsIgnoreCase(word)) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * URL编码
     */
    private String encodeUrl(String value) {
        try {
            return java.net.URLEncoder.encode(value, "UTF-8");
        } catch (Exception e) {
            return value;
        }
    }
    
    /**
     * 格式化菌株信息为易读的Markdown格式
     * @param isEnglish 是否使用英文
     */
    private String formatStrainInfo(Object row, int index, boolean isEnglish) {
        StringBuilder info = new StringBuilder();
        info.append("**#").append(index).append("** ");
        
        // 定义标签（根据语言）
        String labelStrainNumber = isEnglish ? "Strain Number" : "菌株编号";
        String labelDomain = isEnglish ? "Domain" : "域";
        String labelPhylum = isEnglish ? "Phylum" : "门";
        String labelGenus = isEnglish ? "Genus" : "属";
        String labelSpecies = isEnglish ? "Species" : "种";
        String labelGramStain = isEnglish ? "Gram Stain" : "革兰氏染色";
        String labelCellShape = isEnglish ? "Cell Shape" : "细胞形态";
        String labelIsolationSource = isEnglish ? "Isolation Source" : "分离来源";
        String labelCountry = isEnglish ? "Country" : "国家";
        
        // 使用反射获取关键字段
        try {
            Class<?> clazz = row.getClass();
            
            // 获取学名
            java.lang.reflect.Method getScientificName = clazz.getMethod("getScientificName");
            Object scientificName = getScientificName.invoke(row);
            if (scientificName != null) {
                info.append("**").append(scientificName).append("**\n\n");
            }
            
            // 获取菌株编号
            java.lang.reflect.Method getStrainNumber = clazz.getMethod("getStrainNumber");
            Object strainNumber = getStrainNumber.invoke(row);
            if (strainNumber != null) {
                info.append("- **").append(labelStrainNumber).append(":** ").append(strainNumber).append("\n");
            }
            
            // 获取分类信息
            java.lang.reflect.Method getDomain = clazz.getMethod("getDomain");
            Object domain = getDomain.invoke(row);
            if (domain != null) {
                info.append("- **").append(labelDomain).append(":** ").append(domain).append("\n");
            }
            
            java.lang.reflect.Method getPhylum = clazz.getMethod("getPhylum");
            Object phylum = getPhylum.invoke(row);
            if (phylum != null) {
                info.append("- **").append(labelPhylum).append(":** ").append(phylum).append("\n");
            }
            
            java.lang.reflect.Method getGenus = clazz.getMethod("getGenus");
            Object genus = getGenus.invoke(row);
            if (genus != null) {
                info.append("- **").append(labelGenus).append(":** ").append(genus).append("\n");
            }
            
            java.lang.reflect.Method getSpecies = clazz.getMethod("getSpecies");
            Object species = getSpecies.invoke(row);
            if (species != null) {
                info.append("- **").append(labelSpecies).append(":** ").append(species).append("\n");
            }
            
            // 获取形态特征
            java.lang.reflect.Method getGramStain = clazz.getMethod("getGramStain");
            Object gramStain = getGramStain.invoke(row);
            if (gramStain != null) {
                info.append("- **").append(labelGramStain).append(":** ").append(gramStain).append("\n");
            }
            
            java.lang.reflect.Method getCellShape = clazz.getMethod("getCellShape");
            Object cellShape = getCellShape.invoke(row);
            if (cellShape != null) {
                info.append("- **").append(labelCellShape).append(":** ").append(cellShape).append("\n");
            }
            
            // 获取分离来源
            java.lang.reflect.Method getIsolationSourceLevel1 = clazz.getMethod("getIsolationSourceLevel1");
            Object isolationSource = getIsolationSourceLevel1.invoke(row);
            if (isolationSource != null) {
                info.append("- **").append(labelIsolationSource).append(":** ").append(isolationSource).append("\n");
            }
            
            // 获取地理位置
            java.lang.reflect.Method getCountry = clazz.getMethod("getCountry");
            Object country = getCountry.invoke(row);
            if (country != null) {
                info.append("- **").append(labelCountry).append(":** ").append(country).append("\n");
            }
            
        } catch (Exception e) {
            // 如果反射失败，返回简化信息
            info.append(isEnglish ? "(Please view details in the system)\n" : "(详细信息请在系统中查看)\n");
        }
        
        return info.toString();
    }
}
