package com.ai.casemind.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@AllArgsConstructor
@Builder
public class DocumentElement {

    private String type;   // TEXT / TABLE / IMAGE
    private String content;
    private int page;
    private int order;

}
