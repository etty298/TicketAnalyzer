package com.ticketanalyzer;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;

import java.io.FileReader;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class TicketAnalyzer {

    public static void main(String[] args) {
        if (args.length == 0) {
            System.out.println("Usage: java TicketAnalyzer <path_to_tickets.json>");
            System.exit(0);
        }

        String filePath = args[0];

        JSONParser parser = new JSONParser();


        try (FileReader fileReader = new FileReader(filePath)){

            JSONObject jsonObject = (JSONObject) parser.parse(fileReader);

            if (!jsonObject.containsKey("tickets")) {
                System.err.println("Error: Wrong JSON file");
                System.exit(1);
            }

            JSONArray ticketsArray = (JSONArray) jsonObject.get("tickets");

            List<Ticket> vvoToTlvTickets = new ArrayList<>();

            for (Object obj : ticketsArray) {
                JSONObject ticketJson = (JSONObject) obj;

                String origin = (String) ticketJson.get("origin");
                String destination = (String) ticketJson.get("destination");

                if ("VVO".equals(origin) && "TLV".equals(destination)) {
                    Ticket ticket = new Ticket();
                    ticket.origin = origin;
                    ticket.originName = (String) ticketJson.get("origin_name");
                    ticket.destination = destination;
                    ticket.destinationName = (String) ticketJson.get("destination_name");
                    ticket.departureDate = (String) ticketJson.get("departure_date");
                    ticket.departureTime = (String) ticketJson.get("departure_time");
                    ticket.arrivalDate = (String) ticketJson.get("arrival_date");
                    ticket.arrivalTime = (String) ticketJson.get("arrival_time");
                    ticket.carrier = (String) ticketJson.get("carrier");
                    ticket.stops = getInt(ticketJson, "stops");
                    ticket.price = getInt(ticketJson, "price");

                    vvoToTlvTickets.add(ticket);
                }
            }

            if (vvoToTlvTickets.isEmpty()) {
                System.out.println("No tickets found for route VVO-TLV");
                return;
            }

            Map<String, Long> minFlightTimeByCarrier = calculateMinFlightTime(vvoToTlvTickets);

            double[] priceStats = calculatePriceDifference(vvoToTlvTickets);
            double meanPrice = priceStats[0];
            double medianPrice = priceStats[1];
            double difference = meanPrice - medianPrice;

            for (Map.Entry<String, Long> entry : minFlightTimeByCarrier.entrySet()) {
                long minutes = entry.getValue();
                long hours = minutes / 60;
                long remainingMinutes = minutes % 60;
                System.out.
                        printf("%s: %d часов %d минут%n",
                                entry.getKey(), hours, remainingMinutes);
            }

            System.out.printf("\nСредняя цена: %.2f руб.%n", meanPrice);
            System.out.printf("Медианная цена: %.2f руб.%n", medianPrice);
            System.out.printf("Разница: %.2f руб.%n", difference);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static int getInt(JSONObject json, String key) {
        Object value = json.get(key);
        if (value instanceof Long) {
            return ((Long) value).intValue();
        } else if (value instanceof Integer) {
            return (Integer) value;
        } else if (value instanceof String) {
            return Integer.parseInt((String) value);
        }
        return 0;
    }

    private static Map<String, Long> calculateMinFlightTime(List<Ticket> tickets) {
        Map<String, Long> minTimes = new HashMap<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yy H:mm");

        for (Ticket ticket : tickets) {
            try {
                String departureStr = ticket.departureDate + " " + ticket.departureTime;
                String arrivalStr = ticket.arrivalDate + " " + ticket.arrivalTime;

                LocalDateTime departure = LocalDateTime.parse(departureStr, formatter);
                LocalDateTime arrival = LocalDateTime.parse(arrivalStr, formatter);

                long durationMinutes = java.time.Duration.between(departure, arrival).toMinutes();

                minTimes.merge(ticket.carrier, durationMinutes,
                        (oldVal, newVal) -> Math.min(oldVal, newVal));

            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        return minTimes;
    }

    private static double[] calculatePriceDifference(List<Ticket> tickets) {
        List<Integer> prices = new ArrayList<>();
        double sum = 0;

        for (Ticket ticket : tickets) {
            prices.add(ticket.price);
            sum += ticket.price;
        }

        double mean = sum / prices.size();

        Collections.sort(prices);
        double median;
        int size = prices.size();

        if (size % 2 == 0) {
            median = (prices.get(size/2 - 1) + prices.get(size/2)) / 2.0;
        } else {
            median = prices.get(size/2);
        }

        return new double[]{mean, median};
    }

    static class Ticket {
        String origin;
        String originName;
        String destination;
        String destinationName;
        String departureDate;
        String departureTime;
        String arrivalDate;
        String arrivalTime;
        String carrier;
        int stops;
        int price;

        @Override
        public String toString() {
            return carrier + " " + price + " руб.";
        }
    }
}
