# HRMS Portal

A comprehensive Human Resource Management System portal built with Java Servlets, SQLite, HTML5, CSS3, and JavaScript/jQuery.

## Features

- **User Authentication**: Login/Logout with role-based access (Admin, TL, User)
- **Attendance Management**: Check In/Out, Break In/Out with automatic time tracking
- **Leave Management**: Submit leave requests, TL approval workflow
- **Break Requests**: Request break in/out with TL approval
- **User Management**: Admin can add/delete users
- **Schedule Upload**: Admin can upload attendance schedules (CSV)
- **Reports**: Day-wise, month-wise, and overall attendance reports
- **Chat System**: Internal messaging between users with online/offline status
- **Auto-Logout**: Automatic logout after 12 hours of inactivity
- **Modern UI**: Beautiful design with gradient backgrounds and responsive layout

## Technology Stack

- **Backend**: Java Servlets
- **Database**: SQLite (local file-based)
- **Server**: Embedded Jetty Server
- **Frontend**: HTML5, CSS3, JavaScript, jQuery
- **Design**: Modern UI with Unsplash background images

## Prerequisites

- Java JDK 8 or higher
- SQLite JDBC Driver
- Jetty Server libraries

## Setup Instructions

### 1. Download Dependencies

You need to download the following JAR files and place them in a `lib` folder:

- `sqlite-jdbc-3.x.x.jar` - Download from [SQLite JDBC](https://github.com/xerial/sqlite-jdbc)
- `jetty-server-9.4.x.jar` - Download from [Eclipse Jetty](https://www.eclipse.org/jetty/)
- `jetty-servlet-9.4.x.jar` - Download from [Eclipse Jetty](https://www.eclipse.org/jetty/)
- `servlet-api-4.0.jar` - Download from [Maven Central](https://mvnrepository.com/artifact/javax.servlet/javax.servlet-api)

### 2. Project Structure

```
hrms/
├── src/
│   └── main/
│       ├── java/
│       │   └── com/hrms/
│       │       ├── servlets/
│       │       ├── model/
│       │       ├── dao/
│       │       ├── util/
│       │       └── Main.java
│       └── webapp/
│           ├── WEB-INF/
│           │   └── web.xml
│           ├── css/
│           │   └── style.css
│           ├── js/
│           │   └── main.js
│           ├── index.html
│           ├── dashboard.html
│           ├── attendance.html
│           ├── leave.html
│           ├── admin.html
│           ├── tl.html
│           ├── reports.html
│           └── chat.html
├── lib/
│   ├── sqlite-jdbc.jar
│   ├── jetty-server.jar
│   ├── jetty-servlet.jar
│   └── servlet-api.jar
└── README.md
```

### 3. Compile and Run

#### Using Command Line:

1. Compile Java files:
```bash
javac -cp "lib/*" -d build src/main/java/com/hrms/**/*.java
```

2. Run the application:
```bash
java -cp "build:lib/*" com.hrms.Main
```

#### Using IDE (Eclipse/IntelliJ):

1. Create a new Java project
2. Add all JAR files from `lib` folder to the project's classpath
3. Set source folder to `src/main/java`
4. Run `com.hrms.Main` class

### 4. Access the Application

Once the server starts, open your web browser and navigate to:
```
http://localhost:8080/index.html
```

## Default Credentials

- **Admin**: 
  - Username: `admin`
  - Password: `admin123`

- **Team Leader (TL)**: 
  - Username: `tl`
  - Password: `tl123`

- **User**: 
  - Username: `user`
  - Password: `user123`

## Features by Role

### Admin
- Add/Delete users
- Upload attendance schedules
- View all reports
- Access chat

### Team Leader (TL)
- Approve/Reject leave requests
- Approve/Reject break requests
- View reports
- Access chat

### User
- Check In/Out
- Break In/Out
- Request break in/out (requires TL approval)
- Submit leave requests
- View own attendance and reports
- Access chat

## Database

The application uses SQLite database stored as `database.db` file. The database is automatically created and initialized when you first run the application.

## Session Management

- Sessions are valid for 12 hours
- Automatic logout after 12 hours of inactivity
- Session timer displayed on dashboard

## Notes

- The application runs on localhost:8080 by default
- All data is stored locally in SQLite database
- No external database setup required
- Perfect for local development and testing

## Troubleshooting

1. **Port 8080 already in use**: Change the port number in `Main.java` (line 20)
2. **ClassNotFoundException**: Make sure all JAR files are in the classpath
3. **Database errors**: Delete `database.db` file and restart the application
4. **404 errors**: Ensure webapp folder structure is correct

## License

This is a basic implementation for educational purposes.

