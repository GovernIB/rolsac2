package es.caib.rolsac2.rest.api.interna.openapi;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Iterator;
import java.util.Map;

/** Normaliza exclusivamente el documento OpenAPI generado en Maven. */
public final class OpenApiPostProcessor {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String PREFIX = "#/components/schemas/";
    private OpenApiPostProcessor() { }

    public static void main(String[] args) throws Exception {
        if (args.length != 2) throw new IllegalArgumentException("Uso: openapi.json directorio-config");
        Path file = Paths.get(args[0]);
        Path configDir = Paths.get(args[1]);
        ObjectNode doc = (ObjectNode) JSON.readTree(file.toFile());
        JsonNode cfg = JSON.readTree(configDir.resolve("config.json").toFile());
        ObjectNode schemas = object(doc.path("components").path("schemas"), "components.schemas");
        ObjectNode base = object(schemas.path("RespuestaBase"), "RespuestaBase");
        ObjectNode props = object(base.path("properties"), "RespuestaBase.properties");
        cfg.path("responseDescriptions").fields().forEachRemaining(e -> {
            if (props.has(e.getKey())) object(props.get(e.getKey()), e.getKey()).put("description", e.getValue().asText());
        });
        for (String key : new String[]{"mensaje", "resultadoURL", "resultadoLong", "items", "dateDownload", "pageSize", "status"}) {
            if (props.has(key)) object(props.get(key), key).put("nullable", true);
        }
        base.set("properties", ordered(props, cfg.path("responseOrder")));
        // Geronimo puede omitir el tipo/ref de propiedades anidadas.
        ObjectNode pagination = object(schemas.path("FiltroPaginacion"), "FiltroPaginacion");
        pagination.put("type", "object");
        ObjectNode pagProps = object(pagination.path("properties"), "FiltroPaginacion.properties");
        pagProps.remove("offset");
        ObjectNode sortedPag = JSON.createObjectNode();
        for (String key : new String[]{"page", "size"}) {
            ObjectNode field = object(pagProps.path(key), "FiltroPaginacion." + key);
            // Mantener el tipo Java Integer; los ejemplos de entrada pueden usar cadenas numéricas.
            sortedPag.set(key, field);
        }
        pagination.set("properties", sortedPag);
        pagination.put("description", "Objeto opcional de paginación con page (número de página desde 0) y size (máximo de elementos por página). Ejemplo: page=0, size=10.");
        schemas.elements().forEachRemaining(schema -> {
            JsonNode p = schema.path("properties").path("filtroPaginacion");
            if (p.isObject()) {
                ObjectNode property = (ObjectNode) p;
                property.remove("$ref"); property.remove("type"); property.remove("properties");
                property.putArray("allOf").addObject().put("$ref", PREFIX + "FiltroPaginacion");
                property.put("description", "Objeto con page (número de página desde 0) y size (máximo de elementos por página).");
            }
        });
        cfg.path("schemas").fields().forEachRemaining(e -> {
            if (!schemas.has(e.getKey())) schemas.set(e.getKey(), e.getValue().deepCopy());
        });
        Iterator<Map.Entry<String, JsonNode>> operations = cfg.path("operations").fields();
        while (operations.hasNext()) {
            Map.Entry<String, JsonNode> entry = operations.next();
            String[] key = entry.getKey().split(" ", 2);
            ObjectNode media = object(doc.path("paths").path(key[1]).path(key[0].toLowerCase(java.util.Locale.ROOT))
                    .path("responses").path("200").path("content").path("application/json"), entry.getKey());
            String mode = entry.getValue().path("mode").asText("list");
            String itemType = entry.getValue().path("itemType").asText();
            String responseName;
            if ("list".equals(mode)) {
                if (!schemas.has(itemType)) throw new IllegalArgumentException("Schema inexistente: " + itemType);
                responseName = "RespuestaBase_" + itemType;
                ObjectNode typed = base.deepCopy();
                ObjectNode items = object(typed.path("properties").path("items"), responseName + ".items");
                items.put("type", "array");
                items.put("description", "Lista de objetos de tipo " + itemType + ".");
                items.putObject("items").put("$ref", PREFIX + itemType);
                schemas.set(responseName, typed);
            } else if ("file".equals(mode)) {
                responseName = "RespuestaFichero";
                ObjectNode typed = base.deepCopy();
                typed.put("description", "Respuesta con los ficheros solicitados.");
                ObjectNode result = object(typed.path("properties"), "properties").putObject("resultado");
                result.put("type", "array");
                result.put("description", "Lista de ficheros; contenido Base64 cuando se solicita.");
                result.putObject("items").put("$ref", PREFIX + "Fichero");
                schemas.set(responseName, typed);
            } else if ("scalar".equals(mode)) {
                responseName = "RespuestaBase";
            } else throw new IllegalArgumentException("Modo desconocido: " + mode);
            media.putObject("schema").put("$ref", PREFIX + responseName);
            if (entry.getValue().has("example")) {
                Path exampleFile = configDir.resolve("examples").resolve(entry.getValue().get("example").asText());
                ObjectNode example = object(JSON.readTree(exampleFile.toFile()), exampleFile.toString());
                if ("list".equals(mode) && (!example.path("items").isArray() || example.path("items").size() == 0))
                    throw new IllegalArgumentException("Ejemplo sin items: " + exampleFile);
                if ("file".equals(mode) && (!example.path("resultado").isArray() || example.path("resultado").size() == 0))
                    throw new IllegalArgumentException("Ejemplo sin resultado: " + exampleFile);
                media.remove("example");
                media.remove("examples");
                // Un único ejemplo nombrado: permite distinguir muestras de capturas reales.
                ObjectNode sample = media.putObject("examples").putObject("respuesta200");
                sample.put("summary", entry.getValue().path("exampleDescription").asText("Ejemplo de respuesta"));
                sample.set("value", ordered(example, cfg.path("responseOrder")));
            }
        }
        Path tmp = Files.createTempFile(file.toAbsolutePath().getParent(), "openapi-", ".json");
        try {
            JSON.writerWithDefaultPrettyPrinter().writeValue(tmp.toFile(), doc);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(tmp); }
        System.out.println("OpenAPI normalizado: " + file);
    }

    private static ObjectNode object(JsonNode node, String label) {
        if (!node.isObject()) throw new IllegalArgumentException("Objeto OpenAPI no encontrado: " + label);
        return (ObjectNode) node;
    }
    private static ObjectNode ordered(ObjectNode source, JsonNode order) {
        ObjectNode out = JSON.createObjectNode();
        for (JsonNode name : order) if (source.has(name.asText())) out.set(name.asText(), source.get(name.asText()));
        source.fields().forEachRemaining(e -> { if (!out.has(e.getKey())) out.set(e.getKey(), e.getValue()); });
        return out;
    }
}
