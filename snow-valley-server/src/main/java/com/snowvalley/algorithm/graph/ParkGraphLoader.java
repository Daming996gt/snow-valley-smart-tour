package com.snowvalley.algorithm.graph;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 读取带版本的 JSON 演示路网。配置中的每条边必须显式声明 bidirectional；
 * 缺少该字段或边权非正数时启动失败，避免代码私自推断方向。
 */
@Component
public class ParkGraphLoader {

    private static final Logger log = LoggerFactory.getLogger(ParkGraphLoader.class);
    private static final String REQUIRED_UNIT = "MINUTES";

    private final ParkGraph graph;

    public ParkGraphLoader(ObjectMapper objectMapper,
                           @Value("classpath:config/park-graph-v1.json") Resource resource) {
        this.graph = load(objectMapper, resource);
        log.info("Loaded park graph {}: {} areas, {} undirected edges, {} directed edges",
                graph.version(), graph.areaNames().size(), graph.edges().size(),
                graph.directedEdgeCount());
    }

    public ParkGraph getGraph() {
        return graph;
    }

    static ParkGraph load(ObjectMapper objectMapper, Resource resource) {
        GraphFile file;
        try (InputStream input = resource.getInputStream()) {
            file = objectMapper.readValue(input, GraphFile.class);
        } catch (Exception e) {
            throw new IllegalStateException("无法读取路网配置 park-graph-v1.json", e);
        }
        if (file == null) {
            throw new IllegalStateException("路网配置为空");
        }
        if (file.version() == null || file.version().isBlank()) {
            throw new IllegalStateException("路网配置缺少 version");
        }
        if (!REQUIRED_UNIT.equalsIgnoreCase(file.unit())) {
            throw new IllegalStateException("路网配置 unit 必须为 MINUTES");
        }
        if (file.nodes() == null || file.nodes().isEmpty()) {
            throw new IllegalStateException("路网配置缺少节点");
        }

        Map<String, String> areaNames = new LinkedHashMap<>();
        for (GraphNodeFile node : file.nodes()) {
            if (node.areaCode() == null || node.areaCode().isBlank()
                    || node.areaName() == null || node.areaName().isBlank()) {
                throw new IllegalStateException("路网节点编码与名称不能为空");
            }
            if (areaNames.put(node.areaCode(), node.areaName()) != null) {
                throw new IllegalStateException("路网节点重复: " + node.areaCode());
            }
        }

        if (file.edges() == null || file.edges().isEmpty()) {
            throw new IllegalStateException("路网配置缺少边");
        }
        List<AreaEdge> edges = new ArrayList<>();
        for (GraphEdgeFile edge : file.edges()) {
            if (!areaNames.containsKey(edge.from()) || !areaNames.containsKey(edge.to())) {
                throw new IllegalStateException("边引用了未定义区域: " + edge.from() + " -> " + edge.to());
            }
            if (edge.minutes() == null || edge.minutes() <= 0) {
                throw new IllegalStateException("边权必须为正整数分钟: " + edge.from() + " -> " + edge.to());
            }
            if (edge.bidirectional() == null) {
                throw new IllegalStateException("边必须显式声明 bidirectional: "
                        + edge.from() + " -> " + edge.to());
            }
            edges.add(new AreaEdge(edge.from(), edge.to(), edge.minutes(), edge.bidirectional(),
                    Boolean.TRUE.equals(edge.demoAssumption()), edge.note()));
        }
        return new ParkGraph(file.version(), areaNames, edges);
    }

    private record GraphFile(String version,
                             String unit,
                             String description,
                             Boolean demoOnly,
                             List<GraphNodeFile> nodes,
                             List<GraphEdgeFile> edges,
                             List<String> notes) {
    }

    private record GraphNodeFile(String areaCode, String areaName) {
    }

    private record GraphEdgeFile(String from,
                                 String to,
                                 Integer minutes,
                                 Boolean bidirectional,
                                 Boolean demoAssumption,
                                 String note) {
    }
}
