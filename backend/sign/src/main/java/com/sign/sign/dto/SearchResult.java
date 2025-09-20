package com.sign.sign.dto;

import lombok.Data;
import java.util.List;

@Data
public class SearchResult {

    @Data
    public static class SearchItem {
        private String documentId;
        private double score;
    }

    private List<SearchItem> results;
}
