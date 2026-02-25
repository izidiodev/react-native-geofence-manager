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

- (void)start:(NSArray *)regions options:(NSDictionary *)options resolve:(RCTPromiseResolveBlock)resolve reject:(RCTPromiseRejectBlock)reject
{
  resolve(nil);
}

- (void)stop:(RCTPromiseResolveBlock)resolve reject:(RCTPromiseRejectBlock)reject
{
  resolve(nil);
}

@end
