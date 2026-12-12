import { NativeModule, requireNativeModule } from 'expo';

import { LocalshareNativeModuleEvents } from './LocalshareNative.types';

declare class LocalshareNativeModule extends NativeModule<LocalshareNativeModuleEvents> {
  androidApiLevel: number;
  hello(): string;
  setValueAsync(value: string): Promise<void>;
}

export default requireNativeModule<LocalshareNativeModule>('LocalshareNative');
