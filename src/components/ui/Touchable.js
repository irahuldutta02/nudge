import { Pressable, View } from 'react-native';

/**
 * Pressable whose press highlight follows the control's rounded shape. Android draws the ripple
 * as a rectangle over the view and does not clip it to a border radius, so the Pressable sits in
 * a wrapper that clips to `radius`. `outerStyle` is for layout of the wrapper (flex, position);
 * `style` is the Pressable's own look.
 *
 * @param {import('react-native').PressableProps & { radius?: number, rippleColor: string,
 *   outerStyle?: import('react-native').StyleProp<import('react-native').ViewStyle> }} props
 */
export function Touchable({ radius = 0, rippleColor, outerStyle, style, children, ...rest }) {
  return (
    <View style={[{ borderRadius: radius, overflow: 'hidden' }, outerStyle]}>
      <Pressable android_ripple={{ color: rippleColor }} style={style} {...rest}>
        {children}
      </Pressable>
    </View>
  );
}
