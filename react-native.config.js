module.exports = {
  dependency: {
    platforms: {
      android: {
        packageImportPath: 'import com.geofencemanager.GeofenceManagerPackage;',
        packageInstance: 'new GeofenceManagerPackage()',
      },
      ios: {},
    },
  },
};
