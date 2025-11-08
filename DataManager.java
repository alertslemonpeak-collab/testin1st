import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.text.SimpleDateFormat;

public class DataManager {
    private static final String DATA_DIR = "data";
    private static final String USERS_FILE = DATA_DIR + "/users.json";
    private static final String ATTENDANCE_FILE = DATA_DIR + "/attendance.json";
    private static final String LEAVES_FILE = DATA_DIR + "/leaves.json";
    private static final String BREAKS_FILE = DATA_DIR + "/breaks.json";
    private static final String MESSAGES_FILE = DATA_DIR + "/messages.json";
    
    private SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
    private SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss");
    private SimpleDateFormat datetimeFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
    
    public DataManager() {
        try {
            Files.createDirectories(Paths.get(DATA_DIR));
            initializeDefaultUsers();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
    private void initializeDefaultUsers() {
        List<Map<String, Object>> users = loadUsers();
        if (users.isEmpty()) {
            Map<String, Object> admin = new HashMap<>();
            admin.put("id", 1);
            admin.put("username", "admin");
            admin.put("password", hashPassword("admin123"));
            admin.put("role", "admin");
            admin.put("fullName", "Administrator");
            admin.put("email", "admin@hrms.com");
            admin.put("status", "offline");
            users.add(admin);
            
            Map<String, Object> tl = new HashMap<>();
            tl.put("id", 2);
            tl.put("username", "tl");
            tl.put("password", hashPassword("tl123"));
            tl.put("role", "tl");
            tl.put("fullName", "Team Leader");
            tl.put("email", "tl@hrms.com");
            tl.put("status", "offline");
            users.add(tl);
            
            Map<String, Object> user = new HashMap<>();
            user.put("id", 3);
            user.put("username", "user");
            user.put("password", hashPassword("user123"));
            user.put("role", "user");
            user.put("fullName", "Test User");
            user.put("email", "user@hrms.com");
            user.put("status", "offline");
            users.add(user);
            
            saveUsers(users);
        }
    }
    
    private String hashPassword(String password) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(password.getBytes("UTF-8"));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            return password;
        }
    }
    
    // User operations
    public List<Map<String, Object>> loadUsers() {
        return loadJson(USERS_FILE);
    }
    
    public void saveUsers(List<Map<String, Object>> users) {
        saveJson(USERS_FILE, users);
    }
    
    public Map<String, Object> authenticateUser(String username, String password) {
        List<Map<String, Object>> users = loadUsers();
        String hashed = hashPassword(password);
        for (Map<String, Object> user : users) {
            if (username.equals(user.get("username")) && hashed.equals(user.get("password"))) {
                Map<String, Object> result = new HashMap<>(user);
                result.remove("password");
                return result;
            }
        }
        return null;
    }
    
    public void updateUserStatus(int userId, String status) {
        List<Map<String, Object>> users = loadUsers();
        for (Map<String, Object> user : users) {
            if (((Number) user.get("id")).intValue() == userId) {
                user.put("status", status);
                break;
            }
        }
        saveUsers(users);
    }
    
    public boolean addUser(Map<String, Object> newUser) {
        List<Map<String, Object>> users = loadUsers();
        int maxId = 0;
        for (Map<String, Object> user : users) {
            int id = ((Number) user.get("id")).intValue();
            if (id > maxId) maxId = id;
            if (newUser.get("username").equals(user.get("username"))) {
                return false; // Username exists
            }
        }
        newUser.put("id", maxId + 1);
        newUser.put("password", hashPassword((String) newUser.get("password")));
        newUser.put("status", "offline");
        users.add(newUser);
        saveUsers(users);
        return true;
    }
    
    public boolean deleteUser(int userId) {
        List<Map<String, Object>> users = loadUsers();
        users.removeIf(u -> ((Number) u.get("id")).intValue() == userId);
        saveUsers(users);
        return true;
    }
    
    // Attendance operations
    public List<Map<String, Object>> loadAttendance() {
        return loadJson(ATTENDANCE_FILE);
    }
    
    public void saveAttendance(List<Map<String, Object>> attendance) {
        saveJson(ATTENDANCE_FILE, attendance);
    }
    
    public Map<String, Object> getTodayAttendance(int userId) {
        String today = dateFormat.format(new Date());
        List<Map<String, Object>> attendance = loadAttendance();
        for (Map<String, Object> att : attendance) {
            if (((Number) att.get("userId")).intValue() == userId && today.equals(att.get("date"))) {
                return att;
            }
        }
        return null;
    }
    
    public void checkIn(int userId) {
        String today = dateFormat.format(new Date());
        String now = timeFormat.format(new Date());
        List<Map<String, Object>> attendance = loadAttendance();
        
        Map<String, Object> todayAtt = getTodayAttendance(userId);
        if (todayAtt != null && todayAtt.get("checkInTime") != null) {
            return; // Already checked in
        }
        
        if (todayAtt == null) {
            Map<String, Object> newAtt = new HashMap<>();
            newAtt.put("id", attendance.size() + 1);
            newAtt.put("userId", userId);
            newAtt.put("date", today);
            newAtt.put("checkInTime", now);
            newAtt.put("status", "present");
            newAtt.put("totalWorkHours", 0.0);
            newAtt.put("totalBreakHours", 0.0);
            attendance.add(newAtt);
        } else {
            todayAtt.put("checkInTime", now);
            todayAtt.put("status", "present");
        }
        saveAttendance(attendance);
    }
    
    public void checkOut(int userId) {
        String now = timeFormat.format(new Date());
        Map<String, Object> att = getTodayAttendance(userId);
        if (att == null || att.get("checkInTime") == null) return;
        
        att.put("checkOutTime", now);
        String checkIn = (String) att.get("checkInTime");
        double workHours = calculateHours(checkIn, now) - ((Number) att.get("totalBreakHours")).doubleValue();
        if (workHours < 0) workHours = 0;
        att.put("totalWorkHours", workHours);
        
        List<Map<String, Object>> attendance = loadAttendance();
        saveAttendance(attendance);
    }
    
    public void breakIn(int userId) {
        String now = timeFormat.format(new Date());
        Map<String, Object> att = getTodayAttendance(userId);
        if (att == null || att.get("checkInTime") == null) return;
        att.put("breakInTime", now);
        List<Map<String, Object>> attendance = loadAttendance();
        saveAttendance(attendance);
    }
    
    public void breakOut(int userId) {
        String now = timeFormat.format(new Date());
        Map<String, Object> att = getTodayAttendance(userId);
        if (att == null || att.get("breakInTime") == null) return;
        
        att.put("breakOutTime", now);
        String breakIn = (String) att.get("breakInTime");
        double breakHours = calculateHours(breakIn, now);
        double totalBreak = ((Number) att.get("totalBreakHours")).doubleValue() + breakHours;
        att.put("totalBreakHours", totalBreak);
        
        List<Map<String, Object>> attendance = loadAttendance();
        saveAttendance(attendance);
    }
    
    private double calculateHours(String start, String end) {
        try {
            Date s = timeFormat.parse(start);
            Date e = timeFormat.parse(end);
            return (e.getTime() - s.getTime()) / (1000.0 * 60.0 * 60.0);
        } catch (Exception ex) {
            return 0;
        }
    }
    
    // Leave operations
    public List<Map<String, Object>> loadLeaves() {
        return loadJson(LEAVES_FILE);
    }
    
    public void saveLeaves(List<Map<String, Object>> leaves) {
        saveJson(LEAVES_FILE, leaves);
    }
    
    public void addLeaveRequest(Map<String, Object> leave) {
        List<Map<String, Object>> leaves = loadLeaves();
        int maxId = 0;
        for (Map<String, Object> l : leaves) {
            int id = ((Number) l.get("id")).intValue();
            if (id > maxId) maxId = id;
        }
        leave.put("id", maxId + 1);
        leave.put("status", "pending");
        leave.put("requestedAt", datetimeFormat.format(new Date()));
        leaves.add(leave);
        saveLeaves(leaves);
    }
    
    public List<Map<String, Object>> getLeaveRequestsByUser(int userId) {
        List<Map<String, Object>> leaves = loadLeaves();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> leave : leaves) {
            if (((Number) leave.get("userId")).intValue() == userId) {
                result.add(leave);
            }
        }
        return result;
    }
    
    public List<Map<String, Object>> getPendingLeaves() {
        List<Map<String, Object>> leaves = loadLeaves();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> leave : leaves) {
            if ("pending".equals(leave.get("status"))) {
                result.add(leave);
            }
        }
        return result;
    }
    
    public void approveLeave(int leaveId, int approverId) {
        List<Map<String, Object>> leaves = loadLeaves();
        for (Map<String, Object> leave : leaves) {
            if (((Number) leave.get("id")).intValue() == leaveId) {
                leave.put("status", "approved");
                leave.put("approverId", approverId);
                leave.put("reviewedAt", datetimeFormat.format(new Date()));
                break;
            }
        }
        saveLeaves(leaves);
    }
    
    public void rejectLeave(int leaveId, int approverId) {
        List<Map<String, Object>> leaves = loadLeaves();
        for (Map<String, Object> leave : leaves) {
            if (((Number) leave.get("id")).intValue() == leaveId) {
                leave.put("status", "rejected");
                leave.put("approverId", approverId);
                leave.put("reviewedAt", datetimeFormat.format(new Date()));
                break;
            }
        }
        saveLeaves(leaves);
    }
    
    // Break request operations
    public List<Map<String, Object>> loadBreakRequests() {
        return loadJson(BREAKS_FILE);
    }
    
    public void saveBreakRequests(List<Map<String, Object>> breaks) {
        saveJson(BREAKS_FILE, breaks);
    }
    
    public void addBreakRequest(Map<String, Object> breakReq) {
        List<Map<String, Object>> breaks = loadBreakRequests();
        int maxId = 0;
        for (Map<String, Object> b : breaks) {
            int id = ((Number) b.get("id")).intValue();
            if (id > maxId) maxId = id;
        }
        breakReq.put("id", maxId + 1);
        breakReq.put("status", "pending");
        breakReq.put("requestedAt", datetimeFormat.format(new Date()));
        breaks.add(breakReq);
        saveBreakRequests(breaks);
    }
    
    public List<Map<String, Object>> getPendingBreakRequests() {
        List<Map<String, Object>> breaks = loadBreakRequests();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> br : breaks) {
            if ("pending".equals(br.get("status"))) {
                result.add(br);
            }
        }
        return result;
    }
    
    public void approveBreakRequest(int breakId, int approverId) {
        List<Map<String, Object>> breaks = loadBreakRequests();
        for (Map<String, Object> br : breaks) {
            if (((Number) br.get("id")).intValue() == breakId) {
                br.put("status", "approved");
                br.put("approverId", approverId);
                break;
            }
        }
        saveBreakRequests(breaks);
    }
    
    public void rejectBreakRequest(int breakId, int approverId) {
        List<Map<String, Object>> breaks = loadBreakRequests();
        for (Map<String, Object> br : breaks) {
            if (((Number) br.get("id")).intValue() == breakId) {
                br.put("status", "rejected");
                br.put("approverId", approverId);
                break;
            }
        }
        saveBreakRequests(breaks);
    }
    
    // Message operations
    public List<Map<String, Object>> loadMessages() {
        return loadJson(MESSAGES_FILE);
    }
    
    public void saveMessages(List<Map<String, Object>> messages) {
        saveJson(MESSAGES_FILE, messages);
    }
    
    public void addMessage(int fromUserId, int toUserId, String message) {
        List<Map<String, Object>> messages = loadMessages();
        int maxId = 0;
        for (Map<String, Object> m : messages) {
            int id = ((Number) m.get("id")).intValue();
            if (id > maxId) maxId = id;
        }
        Map<String, Object> msg = new HashMap<>();
        msg.put("id", maxId + 1);
        msg.put("fromUserId", fromUserId);
        msg.put("toUserId", toUserId);
        msg.put("message", message);
        msg.put("timestamp", datetimeFormat.format(new Date()));
        msg.put("readStatus", 0);
        messages.add(msg);
        saveMessages(messages);
    }
    
    public List<Map<String, Object>> getMessages(int fromUserId, int toUserId) {
        List<Map<String, Object>> messages = loadMessages();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> msg : messages) {
            int from = ((Number) msg.get("fromUserId")).intValue();
            int to = ((Number) msg.get("toUserId")).intValue();
            if ((from == fromUserId && to == toUserId) || (from == toUserId && to == fromUserId)) {
                result.add(msg);
            }
        }
        return result;
    }
    
    // Report operations
    public List<Map<String, Object>> getAttendanceByDateRange(int userId, String startDate, String endDate) {
        List<Map<String, Object>> attendance = loadAttendance();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> att : attendance) {
            if (((Number) att.get("userId")).intValue() == userId) {
                String date = (String) att.get("date");
                if (date.compareTo(startDate) >= 0 && date.compareTo(endDate) <= 0) {
                    result.add(att);
                }
            }
        }
        return result;
    }
    
    // JSON file operations
    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> loadJson(String filename) {
        try {
            File file = new File(filename);
            if (!file.exists()) {
                return new ArrayList<>();
            }
            StringBuilder content = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new FileReader(file))) {
                String line;
                while ((line = br.readLine()) != null) {
                    content.append(line);
                }
            }
            if (content.length() == 0) {
                return new ArrayList<>();
            }
            return parseJsonArray(content.toString());
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }
    
    private void saveJson(String filename, List<Map<String, Object>> data) {
        try {
            String json = toJsonArray(data);
            try (PrintWriter pw = new PrintWriter(new FileWriter(filename))) {
                pw.print(json);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    // Simple JSON parser (basic implementation)
    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> parseJsonArray(String json) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (json == null || json.trim().isEmpty() || !json.trim().startsWith("[")) {
            return result;
        }
        json = json.trim();
        if (json.equals("[]")) return result;
        
        // Simple parsing - remove brackets and split by objects
        json = json.substring(1, json.length() - 1);
        String[] objects = json.split("\\},\\s*\\{");
        for (int i = 0; i < objects.length; i++) {
            String obj = objects[i];
            if (i == 0) obj = obj + "}";
            else if (i == objects.length - 1) obj = "{" + obj;
            else obj = "{" + obj + "}";
            
            Map<String, Object> map = parseJsonObject(obj);
            if (map != null) result.add(map);
        }
        return result;
    }
    
    private Map<String, Object> parseJsonObject(String json) {
        Map<String, Object> map = new HashMap<>();
        json = json.trim();
        if (!json.startsWith("{") || !json.endsWith("}")) return map;
        json = json.substring(1, json.length() - 1);
        
        String[] pairs = json.split(",");
        for (String pair : pairs) {
            String[] kv = pair.split(":", 2);
            if (kv.length == 2) {
                String key = kv[0].trim().replaceAll("\"", "");
                String value = kv[1].trim();
                
                if (value.startsWith("\"") && value.endsWith("\"")) {
                    map.put(key, value.substring(1, value.length() - 1));
                } else if (value.equals("true") || value.equals("false")) {
                    map.put(key, Boolean.parseBoolean(value));
                } else if (value.matches("\\d+")) {
                    map.put(key, Integer.parseInt(value));
                } else if (value.matches("\\d+\\.\\d+")) {
                    map.put(key, Double.parseDouble(value));
                } else {
                    map.put(key, value);
                }
            }
        }
        return map;
    }
    
    public String toJsonArray(List<Map<String, Object>> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(toJsonObject(list.get(i)));
        }
        sb.append("]");
        return sb.toString();
    }
    
    private String toJsonObject(Map<String, Object> map) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            if (!first) sb.append(",");
            sb.append("\"").append(entry.getKey()).append("\":");
            Object value = entry.getValue();
            if (value instanceof String) {
                sb.append("\"").append(escapeJson((String) value)).append("\"");
            } else if (value instanceof Number || value instanceof Boolean) {
                sb.append(value);
            } else {
                sb.append("\"").append(value).append("\"");
            }
            first = false;
        }
        sb.append("}");
        return sb.toString();
    }
    
    private String escapeJson(String str) {
        return str.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }
}

