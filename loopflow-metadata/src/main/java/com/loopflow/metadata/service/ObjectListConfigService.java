package com.loopflow.metadata.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.postgresql.util.PGobject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ObjectListConfigService {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public List<Map<String, Object>> list(String objectId) {
        return jdbcTemplate.queryForList("SELECT id, object_id, list_key, name, is_default, options, columns FROM object_list_configs WHERE object_id = ? ORDER BY is_default DESC, updated_at DESC", objectId);
    }

    public String create(String objectId, Map<String, Object> payload) throws Exception {
        String id = UUID.randomUUID().toString().replace("-", "");
        String listKey = (String) payload.getOrDefault("key", id.substring(0, 8));
        String name = (String) payload.getOrDefault("name", listKey);
        Object options = payload.get("options");
        Object columns = payload.get("columns");

        PGobject optionsJson = new PGobject();
        optionsJson.setType("jsonb");
        optionsJson.setValue(options == null ? "{}" : objectMapper.writeValueAsString(options));

        PGobject columnsJson = new PGobject();
        columnsJson.setType("jsonb");
        columnsJson.setValue(columns == null ? "[]" : objectMapper.writeValueAsString(columns));

        Timestamp now = Timestamp.from(Instant.now());
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement("INSERT INTO object_list_configs (id, object_id, list_key, name, is_default, options, columns, created_at, updated_at) VALUES (?,?,?,?,?,?,?,?,?)");
            ps.setString(1, id);
            ps.setString(2, objectId);
            ps.setString(3, listKey);
            ps.setString(4, name);
            ps.setBoolean(5, false);
            ps.setObject(6, optionsJson);
            ps.setObject(7, columnsJson);
            ps.setTimestamp(8, now);
            ps.setTimestamp(9, now);
            return ps;
        });
        return id;
    }

    public void update(String objectId, String listId, Map<String, Object> payload) throws Exception {
        String name = (String) payload.get("name");
        Object options = payload.get("options");
        Object columns = payload.get("columns");

        PGobject optionsJson = new PGobject();
        optionsJson.setType("jsonb");
        optionsJson.setValue(options == null ? null : objectMapper.writeValueAsString(options));

        PGobject columnsJson = new PGobject();
        columnsJson.setType("jsonb");
        columnsJson.setValue(columns == null ? null : objectMapper.writeValueAsString(columns));

        Timestamp now = Timestamp.from(Instant.now());
        jdbcTemplate.update(con -> {
            String sql = "UPDATE object_list_configs SET name = COALESCE(?, name), options = COALESCE(?, options), columns = COALESCE(?, columns), updated_at = ? WHERE id = ? AND object_id = ?";
            PreparedStatement ps = con.prepareStatement(sql);
            ps.setString(1, name);
            ps.setObject(2, options == null ? null : optionsJson);
            ps.setObject(3, columns == null ? null : columnsJson);
            ps.setTimestamp(4, now);
            ps.setString(5, listId);
            ps.setString(6, objectId);
            return ps;
        });
    }

    public void delete(String objectId, String listId) {
        jdbcTemplate.update("DELETE FROM object_list_configs WHERE id = ? AND object_id = ?", listId, objectId);
    }

    public void setDefault(String objectId, String listId) {
        jdbcTemplate.update("UPDATE object_list_configs SET is_default = FALSE WHERE object_id = ?", objectId);
        jdbcTemplate.update("UPDATE object_list_configs SET is_default = TRUE WHERE id = ? AND object_id = ?", listId, objectId);
    }
}


