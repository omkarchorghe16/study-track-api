package com.studytrack.api.catalog;

import com.studytrack.api.catalog.CatalogRoleDtos.AvailableRoleResponse;

import java.util.List;

/**
 * The roles the app knows, by department. A role is given its department when it is created; V27 did the same for
 * the roles that existed then. A role added by CSV under another name has no department.
 */
final class CatalogRoleDirectory {
    private static final List<Department> DEPARTMENTS = List.of(
            new Department("Software development", List.of(
                    "Full-Stack Java Developer", "Python Developer", "Angular Developer", "React Developer",
                    "Mobile Developer", "Software Engineering Essentials", "Frontend Developer",
                    "Backend Developer", "Node.js Developer", ".NET Developer", "PHP Developer", "Go Developer",
                    "Rust Developer", "C++ Developer", "Ruby on Rails Developer", "iOS Developer",
                    "Android Developer", "Game Developer", "Embedded Software Engineer", "Blockchain Developer",
                    "AR/VR Developer", "API and Integration Developer")),
            new Department("Cloud, DevOps and infrastructure", List.of(
                    "DevOps Engineer", "Cloud Engineer", "Cloud Architect", "Site Reliability Engineer",
                    "Platform Engineer", "Release Engineer", "Network Engineer", "Systems Administrator",
                    "Linux Administrator", "Database Administrator", "Storage and Backup Engineer")),
            new Department("Data and AI", List.of(
                    "Data Engineer", "Data Analyst", "Data Scientist", "BI Developer", "Analytics Engineer",
                    "Data Architect", "Machine Learning Engineer", "AI Engineer", "MLOps Engineer",
                    "NLP Engineer", "Computer Vision Engineer")),
            new Department("Cybersecurity", List.of(
                    "Security Engineer", "SOC Analyst", "Penetration Tester", "Application Security Engineer",
                    "Cloud Security Engineer", "Network Security Engineer",
                    "Identity and Access Management Engineer", "Incident Responder", "Digital Forensics Analyst",
                    "GRC Analyst")),
            new Department("Quality and testing", List.of(
                    "QA and Test Automation Engineer", "Manual QA Tester", "Performance Test Engineer",
                    "Security Tester")),
            new Department("Enterprise platforms", List.of(
                    "Salesforce Developer", "Salesforce Administrator", "SAP Consultant", "ServiceNow Developer",
                    "Workday Consultant", "Oracle ERP Consultant", "Microsoft Dynamics 365 Developer",
                    "SharePoint Developer", "Power Platform Developer", "RPA Developer", "Mainframe Developer")),
            new Department("Architecture and leadership", List.of(
                    "Software Architect", "Engineering Manager", "Solutions Architect", "Enterprise Architect",
                    "Technical Lead", "Technical Program Manager", "IT Manager", "CTO")),
            new Department("Product, design and delivery", List.of(
                    "Scrum Master", "Product Owner", "Business Analyst", "Project Manager", "Product Manager",
                    "UX Designer", "UI Designer", "UX Researcher", "Technical Writer", "Release Manager")),
            new Department("Support and customer-facing", List.of(
                    "IT Support Specialist", "Help Desk Technician", "Application Support Engineer",
                    "Developer Advocate", "Sales Engineer", "Implementation Consultant", "IT Auditor")));

    private CatalogRoleDirectory() {
    }

    /** The department of the role with this name (ignoring case), or null when the role is not listed. */
    static String findDepartment(String roleName) {
        return DEPARTMENTS.stream()
                .filter(department -> department.roles().stream().anyMatch(roleName::equalsIgnoreCase))
                .map(Department::name)
                .findFirst().orElse(null);
    }

    /** Every listed role, in the order of the list. */
    static List<AvailableRoleResponse> listRoles() {
        return DEPARTMENTS.stream()
                .flatMap(department -> department.roles().stream()
                        .map(role -> new AvailableRoleResponse(role, department.name())))
                .toList();
    }

    private record Department(String name, List<String> roles) {
    }
}
