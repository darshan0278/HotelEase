# Presenting HotelEase

**Repository description.** Java 21 and React hotel booking portfolio project using Spring Boot, MySQL, Flyway, and simulated payments.

**Resume entry.** Built a hotel booking application with a React frontend and a secured Spring Boot REST API. Used MySQL and Flyway for persistent schema management and verified concurrent reservations against the last unit of room inventory.

## Two-minute introduction

HotelEase is a hotel booking application for customers and hotel administrators. Customers search for a hotel, choose a room, check dates, reserve it, and run a simulated payment. Administrators manage inventory and view booking, customer, and payment statistics. I used React and Axios for the browser, Spring Boot for the API, and MySQL for persistence. Flyway creates the schema from versioned migrations. Spring Security uses BCrypt and signed JWTs, and the browser authenticates with a protected cookie. State-changing requests also require a CSRF token.

The most interesting part was handling two customers trying to reserve the last room at the same time. The booking transaction locks the inventory row before reading conflicting bookings and saving the reservation. I tested that behavior with two threads and MySQL. I also kept payment and booking updates in a database transaction, so the simulation can confirm a booking or record a decline consistently.

## Five-minute walkthrough

1. Search for a hotel and open a room. Point out that both views load records from MySQL through the API.
2. Pick a stay and reserve the room. Explain the dated inventory check and why the server checks it again while holding a lock.
3. Select a simulated decline, retry with approval, and open booking history. Explain the booking and payment relationship.
4. Sign in as admin and show booking and customer management. Explain how a customer request to an admin endpoint is rejected by Spring Security.
5. Show a Flyway migration and the test report. Describe the code path from controller to service to repository.

## Practice questions

- Why do you use `LocalDate` for stay dates and `BigDecimal` for price?
- What happens when a customer checks out on the same day another checks in?
- Why does the availability check need to be repeated inside the booking transaction?
- What does Flyway do when a migration script is edited after deployment?
- What is the difference between authentication, role authorization, and resource ownership?
- Why does a JWT in a browser cookie require CSRF protection?
- What database rows change after payment approval, decline, and refund?
- How would you investigate an API that works in Postman but fails in the browser?