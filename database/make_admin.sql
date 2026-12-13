-- Sign up in the application first, then run this once to make that account the first Admin.
-- Change the email to yours.
USE event_management;
UPDATE users SET role = 'ADMIN' WHERE email = 'your-email@example.com';
