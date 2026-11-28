package com.hospitality.room.config;

import com.hospitality.room.entity.InventoryItem;
import com.hospitality.room.entity.Room;
import com.hospitality.room.entity.RoomType;
import com.hospitality.room.repository.InventoryItemRepository;
import com.hospitality.room.repository.RoomRepository;
import java.math.BigDecimal;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("demo")
public class DataSeeder {

    @Bean
    public CommandLineRunner seedRoomsAndStock(RoomRepository rooms, InventoryItemRepository items) {
        return args -> {
            if (rooms.count() == 0) {
                room(rooms, "101", RoomType.SINGLE, "2200.00", 1, 1, "WiFi,TV");
                room(rooms, "102", RoomType.DOUBLE, "3500.00", 2, 1, "WiFi,TV,Minibar");
                room(rooms, "201", RoomType.DOUBLE, "3800.00", 2, 2, "WiFi,TV,Minibar,Balcony");
                room(rooms, "202", RoomType.DELUXE, "5500.00", 3, 2, "WiFi,TV,Minibar,Balcony,Bathtub");
                room(rooms, "301", RoomType.SUITE, "9500.00", 4, 3, "WiFi,TV,Minibar,Living Room,Jacuzzi");
            }
            if (items.count() == 0) {
                item(items, "LIN-TOWEL", "Bath Towel", "LINEN", 240, 60, "PIECE", "180.00");
                item(items, "TOI-SOAP", "Soap Bar 25g", "TOILETRIES", 500, 150, "PIECE", "12.50");
                item(items, "TOI-SHAM", "Shampoo Sachet", "TOILETRIES", 420, 150, "PIECE", "9.00");
                item(items, "MBR-WATER", "Mineral Water 1L", "MINIBAR", 180, 80, "BOTTLE", "22.00");
                item(items, "CLN-DISF", "Disinfectant 5L", "CLEANING", 14, 20, "CAN", "640.00");
            }
        };
    }

    private void room(RoomRepository repo, String number, RoomType type, String price,
                      int capacity, int floor, String amenities) {
        Room room = new Room();
        room.setRoomNumber(number);
        room.setType(type);
        room.setBasePrice(new BigDecimal(price));
        room.setCapacity(capacity);
        room.setFloorNumber(floor);
        room.setAmenities(amenities);
        repo.save(room);
    }

    private void item(InventoryItemRepository repo, String sku, String name, String category,
                      int qty, int reorder, String uom, String cost) {
        InventoryItem item = new InventoryItem();
        item.setSku(sku);
        item.setName(name);
        item.setCategory(category);
        item.setQuantityOnHand(qty);
        item.setReorderLevel(reorder);
        item.setUnitOfMeasure(uom);
        item.setUnitCost(new BigDecimal(cost));
        repo.save(item);
    }
}
