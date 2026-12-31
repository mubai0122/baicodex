import React from 'react';
import { assetUrl } from '../../utils/assets';

export const LogoMark: React.FC<{ size?: number; className?: string; glow?: boolean }> = ({
  size = 36,
  className = '',
  glow = true,
}) => (
  <span
    className={`logo-mark ${glow ? 'logo-mark--glow' : ''} ${className}`}
    style={{ width: size, height: size }}
  >
    <img src={assetUrl('logo.png')} alt="Baicodex" width={size} height={size} draggable={false} />
  </span>
);
