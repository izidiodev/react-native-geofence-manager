#import "GeofenceManager.h"

@implementation GeofenceManager

- (std::shared_ptr<facebook::react::TurboModule>)getTurboModule:
    (const facebook::react::ObjCTurboModule::InitParams &)params
{
    return std::make_shared<facebook::react::NativeGeofenceManagerSpecJSI>(params);
}

+ (NSString *)moduleName
{
  return @"GeofenceManager";
}

- (NSNumber *)multiply:(double)a b:(double)b
{
  return @(a * b);
}

@end
