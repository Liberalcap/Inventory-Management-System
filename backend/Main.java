import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

public final class Main {
    private static final Object LOCK = new Object();
    private static final CustomHashTable inventory = new CustomHashTable();
    private static final SalesHeap maxHeap = new SalesHeap(true);
    private static final SalesHeap minHeap = new SalesHeap(false);
    private static String latestLog = "Inventory ready. Hash table initialized with 11 buckets.";

    private Main() {
    }

    public static void main(String[] args) throws IOException {
        seedInventory();
        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", 8080), 0);
        server.createContext("/api", Main::handleRequest);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        System.out.println("Inventory API listening on http://localhost:8080");
    }

    private static void seedInventory() {
        addSeedProduct(101, "Wireless Mouse", "Warehouse-A", 40, 18);
        addSeedProduct(112, "Mechanical Keyboard", "Store-B", 15, 11);
        addSeedProduct(205, "USB-C Hub", "Warehouse-A", 28, 7);
        addSeedProduct(318, "Laptop Stand", "Store-B", 12, 4);
        addSeedProduct(427, "Webcam HD", "Warehouse-A", 9, 2);
        maxHeap.rebuild(inventory.products());
        minHeap.rebuild(inventory.products());
        latestLog = "Seed complete: H(101) = 2 placed in bucket 2; H(112) = 2 collided at bucket 2 and linearly probed to bucket 3. Max-Heap and Min-Heap built with reheapDown.";
    }

    private static void addSeedProduct(int id, String name, String location, int quantity, int unitsSold) {
        Product product = new Product(id, name, unitsSold);
        product.addStock(location, quantity);
        inventory.insert(product);
    }

    private static void handleRequest(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }

        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();
        try {
            if ("GET".equalsIgnoreCase(method) && "/api/state".equals(path)) {
                synchronized (LOCK) {
                    sendJson(exchange, 200, stateJson());
                }
            } else if ("POST".equalsIgnoreCase(method) && "/api/add".equals(path)) {
                addProduct(parseQuery(exchange), exchange);
            } else if ("POST".equalsIgnoreCase(method) && "/api/sell".equals(path)) {
                sellProduct(parseQuery(exchange), exchange);
            } else {
                sendJson(exchange, 404, "{\"error\":\"Endpoint not found.\"}");
            }
        } catch (IllegalArgumentException exception) {
            sendJson(exchange, 400, "{\"error\":\"" + escapeJson(exception.getMessage()) + "\"}");
        } finally {
            exchange.close();
        }
    }

    private static void addProduct(QueryParams params, HttpExchange exchange) throws IOException {
        int id = positiveInt(params.require("id"), "id");
        String name = requiredText(params.require("name"), "name");
        String location = requiredText(params.require("location"), "location");
        int quantity = positiveInt(params.require("qty"), "qty");
        synchronized (LOCK) {
            Product product = inventory.get(id);
            String hashOperation;
            if (product == null) {
                product = new Product(id, name);
                String listOperation = product.addStock(location, quantity);
                CustomHashTable.InsertResult result = inventory.insert(product);
                hashOperation = "H(" + id + ") = " + result.homeIndex + "; placed in bucket "
                        + result.bucketIndex + (result.collision ? " after linear probing" : " without collision");
                if (result.rehashed) {
                    hashOperation += "; rehashed from " + result.previousCapacity + " to " + result.capacity
                            + " buckets";
                }
                rebuildHeaps();
                latestLog = "Add product: " + hashOperation + ". Singly linked list: " + listOperation
                        + ". Max-Heap and Min-Heap rebuilt with reheapDown.";
            } else {
                String listOperation = product.addStock(location, quantity);
                latestLog = "Restock product " + id + ": existing entry found by H(" + id + ") = "
                        + CustomHashTable.hash(id, inventory.getCapacity()) + " with linear probing as needed. "
                        + "Singly linked list: " + listOperation + ".";
            }
            sendJson(exchange, 200, stateJson());
        }
    }

    private static void sellProduct(QueryParams params, HttpExchange exchange) throws IOException {
        int id = positiveInt(params.require("id"), "id");
        String location = requiredText(params.require("location"), "location");
        int quantity = positiveInt(params.require("qty"), "qty");
        synchronized (LOCK) {
            Product product = inventory.get(id);
            if (product == null) {
                throw new IllegalArgumentException("No product exists with ID " + id + ".");
            }
            int previousSold = product.getUnitsSold();
            product.sellFrom(location, quantity);
            rebuildHeaps();
            latestLog = "Sale recorded: H(" + id + ") = " + CustomHashTable.hash(id, inventory.getCapacity())
                    + "; linked-list node " + location + " decremented by " + quantity + " ("
                    + product.getTotalQuantity() + " units remain across locations); unitsSold "
                    + previousSold + " -> " + product.getUnitsSold()
                    + ". Max-Heap and Min-Heap rebuilt with reheapDown.";
            sendJson(exchange, 200, stateJson());
        }
    }

    private static void rebuildHeaps() {
        Product[] products = inventory.products();
        maxHeap.rebuild(products);
        minHeap.rebuild(products);
    }

    private static String stateJson() {
        StringBuilder json = new StringBuilder();
        json.append("{\"bestSelling\":").append(productJson(maxHeap.root()));
        json.append(",\"worstSelling\":").append(productJson(minHeap.root()));
        json.append(",\"capacity\":").append(inventory.getCapacity());
        json.append(",\"products\":[");
        Product[] products = inventory.products();
        for (int index = 0; index < products.length; index++) {
            if (index > 0) {
                json.append(',');
            }
            json.append(productJson(products[index]));
        }
        json.append("],\"buckets\":[");
        CustomHashTable.BucketInfo[] buckets = inventory.rawBuckets();
        for (int index = 0; index < buckets.length; index++) {
            if (index > 0) {
                json.append(',');
            }
            CustomHashTable.BucketInfo bucket = buckets[index];
            json.append("{\"bucketIndex\":").append(bucket.bucketIndex);
            json.append(",\"product\":").append(productJson(bucket.product));
            json.append(",\"homeIndex\":").append(bucket.homeIndex);
            json.append(",\"collision\":").append(bucket.collision).append('}');
        }
        json.append("],\"log\":\"").append(escapeJson(latestLog)).append("\"}");
        return json.toString();
    }

    private static String productJson(Product product) {
        if (product == null) {
            return "null";
        }
        StringBuilder json = new StringBuilder();
        json.append("{\"productId\":").append(product.getProductId());
        json.append(",\"name\":\"").append(escapeJson(product.getName())).append('"');
        json.append(",\"unitsSold\":").append(product.getUnitsSold());
        json.append(",\"totalQuantity\":").append(product.getTotalQuantity());
        json.append(",\"locations\":[");
        LocationNode location = product.getLocations();
        boolean first = true;
        while (location != null) {
            if (!first) {
                json.append(',');
            }
            json.append("{\"locationName\":\"").append(escapeJson(location.getLocationName())).append('"');
            json.append(",\"quantity\":").append(location.getQuantity()).append('}');
            first = false;
            location = location.getNext();
        }
        json.append("]}");
        return json.toString();
    }

    private static QueryParams parseQuery(HttpExchange exchange) {
        return new QueryParams(exchange.getRequestURI().getRawQuery());
    }

    private static int positiveInt(String value, String field) {
        try {
            int number = Integer.parseInt(value);
            if (number <= 0) {
                throw new IllegalArgumentException(field + " must be a positive integer.");
            }
            return number;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(field + " must be a positive integer.");
        }
    }

    private static String requiredText(String value, String field) {
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException(field + " cannot be empty.");
        }
        return trimmed;
    }

    private static void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "http://localhost:5173");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
    }

    private static void sendJson(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.getResponseBody().flush();
    }

    private static String escapeJson(String value) {
        StringBuilder escaped = new StringBuilder();
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            switch (character) {
                case '"':
                    escaped.append("\\\"");
                    break;
                case '\\':
                    escaped.append("\\\\");
                    break;
                case '\b':
                    escaped.append("\\b");
                    break;
                case '\f':
                    escaped.append("\\f");
                    break;
                case '\n':
                    escaped.append("\\n");
                    break;
                case '\r':
                    escaped.append("\\r");
                    break;
                case '\t':
                    escaped.append("\\t");
                    break;
                default:
                    if (character < 0x20) {
                        escaped.append(String.format("\\u%04x", (int) character));
                    } else {
                        escaped.append(character);
                    }
            }
        }
        return escaped.toString();
    }

    private static final class QueryParams {
        private final String[] keys;
        private final String[] values;

        private QueryParams(String rawQuery) {
            if (rawQuery == null || rawQuery.isEmpty()) {
                keys = new String[0];
                values = new String[0];
                return;
            }
            String[] pairs = rawQuery.split("&");
            keys = new String[pairs.length];
            values = new String[pairs.length];
            for (int index = 0; index < pairs.length; index++) {
                int separator = pairs[index].indexOf('=');
                String rawKey = separator < 0 ? pairs[index] : pairs[index].substring(0, separator);
                String rawValue = separator < 0 ? "" : pairs[index].substring(separator + 1);
                keys[index] = decode(rawKey);
                values[index] = decode(rawValue);
            }
        }

        private String require(String key) {
            String found = null;
            for (int index = 0; index < keys.length; index++) {
                if (keys[index].equals(key)) {
                    if (found != null) {
                        throw new IllegalArgumentException("Query parameter " + key + " must be provided once.");
                    }
                    found = values[index];
                }
            }
            if (found == null) {
                throw new IllegalArgumentException("Missing query parameter: " + key + ".");
            }
            return found;
        }

        private static String decode(String value) {
            try {
                return URLDecoder.decode(value, StandardCharsets.UTF_8);
            } catch (IllegalArgumentException exception) {
                throw new IllegalArgumentException("Query contains invalid URL encoding.");
            }
        }
    }
}
