# Email Notifications for In-Store Sales

## Overview
When creating a new customer account during an in-store sale, the system now automatically sends email notifications to customers with their login credentials and order confirmation.

## Configuration

### application.properties
```properties
# Email / SMTP Configuration
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=bastolayugesh2@gmail.com
spring.mail.password=${MAIL_PASSWORD}
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
spring.mail.properties.mail.smtp.starttls.required=true
app.mail.from=Daena & Harlande <bastolayugesh2@gmail.com>
```

## Email Types

### 1. Welcome Email (New Customers Only)
**Sent when:** A new customer account is created during in-store purchase  
**Contains:**
- Welcome message
- Login credentials (email & password)
- Security recommendation to change password
- Login URL
- Member benefits overview

**Subject:** `Welcome to Daena & Harlande - Your Account Details`

### 2. Order Confirmation Email (All Customers)
**Sent when:** In-store order is successfully created  
**Contains:**
- Thank you message
- Order number
- Total amount
- Order status (Delivered)
- Login URL to view order details

**Subject:** `Order Confirmation - [ORDER_NUMBER]`

## Implementation

### EmailService.java
Location: `src/main/java/com/daena/backend/service/EmailService.java`

**Methods:**
- `sendWelcomeEmail(String toEmail, String firstName, String password)` - Sends welcome email with credentials
- `sendOrderConfirmationEmail(String toEmail, String firstName, String orderNumber, double totalAmount)` - Sends order confirmation

### OrderServiceImpl.java
Updated `createManualOrder()` method to:
1. Store plain password before encoding (for email)
2. Send welcome email to new customers with their credentials
3. Send order confirmation email to all customers
4. Handle email failures gracefully (non-blocking)

## Email Content

### Welcome Email Template
```
Dear [FirstName],

Welcome to Daena & Harlande!

Your account has been created successfully. You can now shop online and track your orders.

Your Login Credentials:
━━━━━━━━━━━━━━━━━━━━
Email: [email]
Password: [password]
━━━━━━━━━━━━━━━━━━━━

IMPORTANT: For security reasons, we recommend changing your password after your first login.

You can log in at: https://daenaharlande.com/login

Start shopping and enjoy exclusive member benefits:
• Track your orders
• Manage your wishlist
• Earn tier rewards
• Get exclusive discounts

If you have any questions, feel free to contact our support team.

Best regards,
The Daena & Harlande Team
```

### Order Confirmation Template
```
Dear [FirstName],

Thank you for your in-store purchase!

Order Details:
━━━━━━━━━━━━━━━━━━━━
Order Number: [ORDER_NUMBER]
Total Amount: NPR [AMOUNT]
Status: Delivered
━━━━━━━━━━━━━━━━━━━━

Your order has been completed and you can view it in your account dashboard.

Log in to view your order: https://daenaharlande.com/login

Thank you for shopping with us!

Best regards,
The Daena & Harlande Team
```

## Error Handling

- Email sending is wrapped in try-catch blocks
- Email failures are logged but don't block order creation
- If email sending fails, the order is still created successfully
- Errors are logged with customer email and error message

## Testing

To test the email functionality:

1. Navigate to `/admin/orders/manual` in the frontend
2. Create an in-store order with a new customer email
3. Provide a password for the new customer
4. Complete the order
5. Check the customer's email inbox for:
   - Welcome email with login credentials
   - Order confirmation email

## Security Notes

- Passwords are only stored in plain text temporarily in memory for email sending
- Passwords are immediately encoded before being saved to database
- Email credentials use Gmail App Password (not regular password)
- STARTTLS encryption is enabled for SMTP connection

## Troubleshooting

**Email not received:**
1. Check spam/junk folder
2. Verify SMTP credentials in application.properties
3. Check backend logs for email sending errors
4. Ensure Gmail allows "Less secure app access" or use App Password
5. Verify port 587 is not blocked by firewall

**Gmail App Password Setup:**
1. Enable 2-Step Verification on Gmail account
2. Go to Google Account > Security > App passwords
3. Generate new app password for "Mail"
4. Use the generated 16-character password in application.properties
