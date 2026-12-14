IF DB_ID(N'CyberGuardDB') IS NULL CREATE DATABASE CyberGuardDB;
GO
USE CyberGuardDB;
GO
IF OBJECT_ID(N'dbo.Incidents', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Incidents (
        IncidentID INT IDENTITY(1,1) PRIMARY KEY,
        Title NVARCHAR(120) NOT NULL,
        Category NVARCHAR(40) NOT NULL CHECK (Category IN (N'Phishing',N'Malware',N'DDoS',N'Unauthorized access',N'Other')),
        Severity NVARCHAR(20) NOT NULL CHECK (Severity IN (N'Low',N'Medium',N'High',N'Critical')),
        Status NVARCHAR(20) NOT NULL DEFAULT N'Open' CHECK (Status IN (N'Open',N'Investigating',N'Resolved'))
    );
    INSERT INTO dbo.Incidents (Title, Category, Severity, Status) VALUES
    (N'Подозрителен имейл', N'Phishing', N'Medium', N'Open'),
    (N'Засечен зловреден файл', N'Malware', N'High', N'Investigating'),
    (N'Необичаен вход в системата', N'Unauthorized access', N'High', N'Resolved');
END;
GO
