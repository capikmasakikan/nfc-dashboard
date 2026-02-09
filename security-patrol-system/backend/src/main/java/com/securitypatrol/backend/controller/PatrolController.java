package com.securitypatrol.backend.controller;

import com.securitypatrol.backend.model.Patrol;
import com.securitypatrol.backend.security.JwtUtil;
import com.securitypatrol.backend.service.PatrolService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/patrols")
@CrossOrigin(origins = "*")
public class PatrolController {

    @Autowired
    private PatrolService patrolService;

    @GetMapping("/my")
public ResponseEntity<?> getMyPatrols(
        @RequestHeader("Authorization") String authHeader
) {
    try {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Missing Authorization header"));
        }

        String token = authHeader.substring(7);
        Long guardId = JwtUtil.extractGuardId(token);

        List<Patrol> patrols = patrolService.getPatrolsByGuardId(guardId);

        List<Map<String, Object>> result = patrols.stream()
                .map(patrol -> {
                    Map<String, Object> map = new java.util.HashMap<>();
                    map.put("patrolId", patrol.getPatrolId());
                    map.put(
                            "checkpointName",
                            patrol.getCheckpoint() != null
                                    ? patrol.getCheckpoint().getCheckpointName()
                                    : "Unknown checkpoint"
                    );
                    
                    map.put("scanTime", patrol.getScanTime());
                    return map;
                })
                .collect(java.util.stream.Collectors.toList());

        return ResponseEntity.ok(result);

    } catch (Exception e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "Session expired"));
    }
    }


    @GetMapping("/admin")
    public ResponseEntity<?> getAllPatrolsForAdmin() {

    List<Patrol> patrols = patrolService.getAllPatrols();

    List<Map<String, Object>> result = patrols.stream()
            .map(patrol -> {
                Map<String, Object> map = new java.util.HashMap<>();
                map.put("patrolId", patrol.getPatrolId());
                map.put("guardName", patrol.getGuard().getName());
                map.put("checkpointName", patrol.getCheckpoint().getCheckpointName());
                map.put("building", patrol.getCheckpoint().getBuilding());
                map.put("floor", patrol.getCheckpoint().getFloor());
                map.put("scanTime", patrol.getScanTime());
                return map;
            })
            .collect(java.util.stream.Collectors.toList());

    return ResponseEntity.ok(result);
    }

    @PostMapping("/scan")
    public ResponseEntity<?> scanPatrol(
            @RequestHeader("Authorization") String authHeader,
            @RequestBody Map<String, String> request
    ) {
        try {
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", "Missing or invalid Authorization header"));
            }

            String token = authHeader.substring(7);
            Long guardId = JwtUtil.extractGuardId(token);

            String nfcTagId = request.get("nfc_tag_id");
            String notes = request.getOrDefault("notes", "");

            if (nfcTagId == null || nfcTagId.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "nfc_tag_id is required"));
            }

            Patrol patrol = patrolService.createPatrol(
                    guardId,
                    nfcTagId,
                    notes
            );

            String checkpointName = patrol.getCheckpoint() != null
                    ? patrol.getCheckpoint().getCheckpointName()
                    : "Unknown checkpoint";

            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                    "message", "Patrol recorded successfully",
                    "checkpointName", checkpointName,
                    "patrolId", patrol.getPatrolId(),
                    "scanTime", patrol.getScanTime()
            ));

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "error", "Session expired or invalid token"
                    ));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deletePatrol(@PathVariable Long id) {
        try {
            patrolService.deletePatrol(id);
            return ResponseEntity.ok(Map.of("message", "Patrol deleted successfully"));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }

}
