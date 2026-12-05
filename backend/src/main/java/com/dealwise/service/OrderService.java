package com.dealwise.service;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

@Service
public class OrderService {
    private final JdbcTemplate db;

    public OrderService(JdbcTemplate db) {
        this.db = db;
    }

    public record Purchase(int dealId, int quantity) {}
    public record Line(int dealId, String title, int quantity, long unitPaise) {}
    public record Receipt(String id, Instant createdAt, long totalPaise, List<Line> items) {}
    private record OrderRow(String id, Instant createdAt, long totalPaise) {}

    @Transactional
    public Receipt checkout(int userId, UUID requestId, List<Purchase> purchases) {
        if (purchases == null || purchases.isEmpty() || purchases.size() > 20) {
            throw invalid("Choose between 1 and 20 catalog items.");
        }
        var items = new ArrayList<Line>();
        var seen = new HashSet<Integer>();
        long total = 0;
        for (Purchase purchase : purchases) {
            if (purchase == null || purchase.dealId() < 1 || purchase.quantity() < 1
                    || purchase.quantity() > 10 || !seen.add(purchase.dealId())) {
                throw invalid("Use distinct catalog items with quantities between 1 and 10.");
            }
            var results = db.query("SELECT title, price FROM deals WHERE id = ?",
                    (row, index) -> new Line(purchase.dealId(), row.getString("title"),
                            purchase.quantity(), toPaise(row.getString("price"))), purchase.dealId());
            if (results.isEmpty()) throw invalid("A selected item is no longer available.");
            var item = results.get(0);
            items.add(item);
            total = Math.addExact(total, Math.multiplyExact(item.unitPaise(), item.quantity()));
        }
        String id = requestId.toString();
        db.update("INSERT INTO storefront_orders (id, user_id, total_paise) VALUES (?, ?, ?)",
                id, userId, total);
        for (Line item : items) {
            db.update("""
                    INSERT INTO storefront_order_items (order_id, deal_id, title, quantity, unit_paise)
                    VALUES (?, ?, ?, ?, ?)
                    """, id, item.dealId(), item.title(), item.quantity(), item.unitPaise());
        }
        return receipt(userId, id);
    }

    public List<Receipt> history(int userId) {
        var rows = db.query("""
                SELECT id, total_paise, created_at FROM storefront_orders
                WHERE user_id = ? ORDER BY created_at DESC, id DESC LIMIT 50
                """, (row, index) -> new OrderRow(row.getString("id"),
                row.getTimestamp("created_at").toInstant(), row.getLong("total_paise")), userId);
        return rows.stream().map(this::readReceipt).toList();
    }

    public Receipt receipt(int userId, String id) {
        return db.query("""
                SELECT id, total_paise, created_at FROM storefront_orders WHERE user_id = ? AND id = ?
                """, (row, index) -> new OrderRow(row.getString("id"),
                row.getTimestamp("created_at").toInstant(), row.getLong("total_paise")), userId, id)
                .stream().findFirst().map(this::readReceipt).orElse(null);
    }

    private Receipt readReceipt(OrderRow row) {
        return new Receipt(row.id(), row.createdAt(), row.totalPaise(), db.query("""
                SELECT deal_id, title, quantity, unit_paise FROM storefront_order_items
                WHERE order_id = ? ORDER BY deal_id
                """, (item, index) -> new Line(item.getInt("deal_id"), item.getString("title"),
                item.getInt("quantity"), item.getLong("unit_paise")), row.id()));
    }

    private static long toPaise(String price) {
        String amount = price.replace("₹", "").replace(",", "").trim();
        return new BigDecimal(amount).movePointRight(2).longValueExact();
    }

    private static ResponseStatusException invalid(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
