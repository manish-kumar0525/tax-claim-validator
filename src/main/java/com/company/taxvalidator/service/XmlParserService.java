package com.company.taxvalidator.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.util.*;

/**
 * Parses an uploaded XML file and extracts all leaf element names and their text values.
 * Uses the standard {@code javax.xml} DOM parser (no JAXB binding needed for dynamic extraction).
 */
@Service
public class XmlParserService {

    /**
     * Extract all leaf element tag names and their text content.
     *
     * @param file uploaded XML file
     * @return map of tag name → text value
     */
    public Map<String, String> parse(MultipartFile file) throws Exception {
        Map<String, String> data = new LinkedHashMap<>();

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        DocumentBuilder builder = factory.newDocumentBuilder();

        try (InputStream is = file.getInputStream()) {
            Document doc = builder.parse(is);
            doc.getDocumentElement().normalize();
            extractLeafElements(doc.getDocumentElement(), data);
        }

        return data;
    }

    /**
     * Extract only the tag names (for use by the MappingAgent).
     */
    public List<String> parseTags(MultipartFile file) throws Exception {
        return new ArrayList<>(parse(file).keySet());
    }

    private void extractLeafElements(Element element, Map<String, String> data) {
        NodeList children = element.getChildNodes();
        boolean hasElementChildren = false;

        for (int i = 0; i < children.getLength(); i++) {
            if (children.item(i) instanceof Element child) {
                hasElementChildren = true;
                extractLeafElements(child, data);
            }
        }

        if (!hasElementChildren) {
            String text = element.getTextContent();
            if (text != null) {
                data.put(element.getTagName(), text.trim());
            }
        }
    }
}
