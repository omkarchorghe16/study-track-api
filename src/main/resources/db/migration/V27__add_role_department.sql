-- The department a role belongs to. New roles get theirs when they are created (CatalogRoleDirectory).
ALTER TABLE study_track.catalog_tracks ADD COLUMN department VARCHAR(80);
COMMENT ON COLUMN study_track.catalog_tracks.department IS 'Department of the role, for grouping; NULL when not known';
UPDATE study_track.catalog_tracks SET department = 'Software development'
    WHERE name IN ('Full-Stack Java Developer', 'Python Developer', 'Angular Developer', 'React Developer', 'Mobile Developer', 'Software Engineering Essentials');
UPDATE study_track.catalog_tracks SET department = 'Cloud, DevOps and infrastructure'
    WHERE name IN ('DevOps Engineer');
UPDATE study_track.catalog_tracks SET department = 'Data and AI'
    WHERE name IN ('Data Engineer');
UPDATE study_track.catalog_tracks SET department = 'Cybersecurity'
    WHERE name IN ('Security Engineer');
UPDATE study_track.catalog_tracks SET department = 'Quality and testing'
    WHERE name IN ('QA and Test Automation Engineer');
UPDATE study_track.catalog_tracks SET department = 'Architecture and leadership'
    WHERE name IN ('Software Architect', 'Engineering Manager');
UPDATE study_track.catalog_tracks SET department = 'Product, design and delivery'
    WHERE name IN ('Scrum Master', 'Product Owner', 'Business Analyst', 'Project Manager');
