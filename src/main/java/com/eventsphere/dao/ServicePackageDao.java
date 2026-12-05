package com.eventsphere.dao;

import com.eventsphere.config.DatabaseConnection;
import com.eventsphere.model.ServicePackage;
import com.eventsphere.util.SqlTypeUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for Service Packages (Basic, Premium, Custom).
 */
public class ServicePackageDao {

    public List<ServicePackage> findAll() throws SQLException {
        String sql = "SELECT package_id, package_name, category, base_price, included_services, default_resources, description " +
                     "FROM service_packages ORDER BY base_price ASC";
        List<ServicePackage> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public Optional<ServicePackage> findById(int packageId) throws SQLException {
        String sql = "SELECT package_id, package_name, category, base_price, included_services, default_resources, description " +
                     "FROM service_packages WHERE package_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, packageId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public ServicePackage create(ServicePackage pkg) throws SQLException {
        String sql = "INSERT INTO service_packages (package_name, category, base_price, included_services, default_resources, description) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, pkg.getPackageName());
            ps.setString(2, pkg.getCategory());
            ps.setDouble(3, pkg.getBasePrice().doubleValue());
            ps.setString(4, pkg.getIncludedServices());
            ps.setString(5, pkg.getDefaultResources());
            ps.setString(6, pkg.getDescription());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    pkg.setPackageId(keys.getInt(1));
                }
            }
        }
        return pkg;
    }

    public void update(ServicePackage pkg) throws SQLException {
        String sql = "UPDATE service_packages SET package_name = ?, category = ?, base_price = ?, " +
                     "included_services = ?, default_resources = ?, description = ? WHERE package_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pkg.getPackageName());
            ps.setString(2, pkg.getCategory());
            ps.setDouble(3, pkg.getBasePrice().doubleValue());
            ps.setString(4, pkg.getIncludedServices());
            ps.setString(5, pkg.getDefaultResources());
            ps.setString(6, pkg.getDescription());
            ps.setInt(7, pkg.getPackageId());
            ps.executeUpdate();
        }
    }

    public void delete(int packageId) throws SQLException {
        String sql = "DELETE FROM service_packages WHERE package_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, packageId);
            ps.executeUpdate();
        }
    }

    private ServicePackage mapRow(ResultSet rs) throws SQLException {
        ServicePackage p = new ServicePackage();
        p.setPackageId(rs.getInt("package_id"));
        p.setPackageName(rs.getString("package_name"));
        p.setCategory(rs.getString("category"));
        p.setBasePrice(SqlTypeUtil.getBigDecimal(rs, "base_price"));
        p.setIncludedServices(rs.getString("included_services"));
        p.setDefaultResources(rs.getString("default_resources"));
        p.setDescription(rs.getString("description"));
        return p;
    }
}
