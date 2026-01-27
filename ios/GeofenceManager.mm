#import "GeofenceManager.h"

@implementation GeofenceManager
- (NSNumber *)multiply:(double)a b:(double)b {
    NSNumber *result = @(a * b);

    return result;
}

- (std::shared_ptr<facebook::react::TurboModule>)getTurboModule:
    (const facebook::react::ObjCTurboModule::InitParams &)params
{
    return std::make_shared<facebook::react::NativeGeofenceManagerSpecJSI>(params);
}

+ (NSString *)moduleName
{
  return @"GeofenceManager";
}

@end
